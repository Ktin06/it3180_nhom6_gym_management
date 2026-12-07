package vn.edu.hust.nhom6.gym.feature.gamification.service;

import java.util.Locale;

/**
 * Rút gọn họ tên hội viên trên bảng xếp hạng để bảo vệ quyền riêng tư (BR-F19-09).
 *
 * <p>Quy tắc: lấy tên gọi (từ cuối cùng) + dấu cách + chữ cái đầu viết hoa kèm dấu chấm của từng từ đứng trước.
 * Ví dụ: {@code "Nguyễn Anh Tú"} → {@code "Tú N.A."}; tên một từ giữ nguyên; bỏ khoảng trắng thừa.
 */
public final class DisplayNames {

    private DisplayNames() {
    }

    public static String shorten(String fullName) {
        if (fullName == null) {
            return "";
        }
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String[] parts = trimmed.split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        StringBuilder sb = new StringBuilder(parts[parts.length - 1]).append(' ');
        for (int i = 0; i < parts.length - 1; i++) {
            int firstCodePoint = parts[i].codePointAt(0);
            String initial = new String(Character.toChars(firstCodePoint)).toUpperCase(Locale.forLanguageTag("vi"));
            sb.append(initial).append('.');
        }
        return sb.toString();
    }
}
