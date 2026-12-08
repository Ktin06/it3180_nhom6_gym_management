package vn.edu.hust.nhom6.gym.feature.hr.dto;

/** Dòng tổng cộng các cột tiền của bảng lương tháng, dùng kiểu {@code long} tránh tràn (F13 T047, contracts §9). */
public record PayrollTotalsDto(
        long baseAmount,
        long commissionAmount,
        long deduction,
        long total) {
    public static final PayrollTotalsDto ZERO = new PayrollTotalsDto(0L, 0L, 0L, 0L);
}
