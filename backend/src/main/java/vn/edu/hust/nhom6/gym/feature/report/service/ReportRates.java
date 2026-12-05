package vn.edu.hust.nhom6.gym.feature.report.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Tiện ích tính tỷ lệ phần trăm dùng chung cho báo cáo F16 (research R5): làm tròn nửa lên 1 chữ số thập phân,
 * mẫu số không dương trả {@code null} (màn hình hiện "—").
 */
public final class ReportRates {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private ReportRates() {
    }

    /** Tính {@code part / whole * 100}, làm tròn {@link RoundingMode#HALF_UP} 1 chữ số; {@code whole <= 0} trả {@code null}. */
    public static BigDecimal percent(long part, long whole) {
        if (whole <= 0) {
            return null;
        }
        return BigDecimal.valueOf(part)
            .multiply(HUNDRED)
            .divide(BigDecimal.valueOf(whole), 1, RoundingMode.HALF_UP);
    }
}
