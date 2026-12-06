package vn.edu.hust.nhom6.gym.feature.promotion.service;

import java.util.Locale;
import java.util.regex.Pattern;

import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;

/** Chuẩn hóa và kiểm tra định dạng mã khuyến mãi (F14 T008, BR-F14-01, research R2). */
public final class PromotionCodes {
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9-]{3,50}$");
    private static final String INVALID_CODE_MESSAGE =
        "Mã khuyến mãi chỉ gồm chữ in hoa A–Z không dấu, số và dấu gạch ngang, dài từ 3 đến 50 ký tự.";

    private PromotionCodes() {
    }

    /** Chuẩn hóa (cắt khoảng trắng hai đầu, chuyển in hoa) và kiểm tra định dạng khi tạo mã mới. */
    public static String normalizeAndValidate(String raw) {
        String normalized = normalize(raw);
        if (!CODE_PATTERN.matcher(normalized).matches()) {
            throw new InvalidRequestException(INVALID_CODE_MESSAGE);
        }
        return normalized;
    }

    /** Chuẩn hóa khi tra cứu/áp mã: cắt khoảng trắng hai đầu và chuyển chữ in hoa. */
    public static String normalize(String raw) {
        if (raw == null) {
            throw new InvalidRequestException(INVALID_CODE_MESSAGE);
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        if (trimmed.isEmpty() || trimmed.length() > 50) {
            throw new InvalidRequestException(INVALID_CODE_MESSAGE);
        }
        return trimmed;
    }
}
