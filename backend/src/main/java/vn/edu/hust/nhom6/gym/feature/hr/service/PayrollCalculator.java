package vn.edu.hust.nhom6.gym.feature.hr.service;

/**
 * Công thức tính bảng lương tháng thuần túy bằng số nguyên {@code long}, không dùng số thực
 * (F13 T044, BR-F13-12, BR-F13-13, research R5).
 */
public final class PayrollCalculator {

    private PayrollCalculator() {
    }

    /** Kết quả tính lương của một nhân viên (VND nguyên). */
    public record Result(int baseAmount, int commissionAmount, int deduction, int total) {
    }

    /**
     * Tính lương tháng cho một nhân viên.
     *
     * <ul>
     *   <li>{@code S = 0} → {@code deduction = 0}.</li>
     *   <li>{@code S > 0} → {@code deduction = (base × V × 2 + S) / (2 × S)} (chia nguyên, làm tròn nửa lên).</li>
     *   <li>{@code total = base + commission - deduction}.</li>
     * </ul>
     *
     * @param baseSalary lương cứng (VND, >= 0)
     * @param commissionAmount tổng hoa hồng buổi PT {@code DONE} (VND, >= 0)
     * @param scheduledShifts tổng số ca chưa bỏ trong tháng ({@code S >= 0})
     * @param absentShifts số ca vắng {@code ABSENT} trong tháng ({@code 0 <= V <= S})
     * @return kết quả lương nguyên VND khớp ràng buộc cột {@code integer} của bảng {@code payrolls}
     */
    public static Result calculate(int baseSalary, long commissionAmount, int scheduledShifts, int absentShifts) {
        if (baseSalary < 0) {
            throw new IllegalArgumentException("Lương cứng không được âm.");
        }
        if (commissionAmount < 0) {
            throw new IllegalArgumentException("Hoa hồng không được âm.");
        }
        if (scheduledShifts < 0 || absentShifts < 0 || absentShifts > scheduledShifts) {
            throw new IllegalArgumentException("Số ca vắng không hợp lệ so với tổng số ca đã xếp.");
        }
        if (commissionAmount > Integer.MAX_VALUE) {
            throw new IllegalStateException("Tổng hoa hồng vượt quá giới hạn lưu trữ.");
        }

        long deductionLong = 0L;
        if (scheduledShifts > 0 && absentShifts > 0) {
            deductionLong = ((long) baseSalary * absentShifts * 2L + scheduledShifts) / (2L * scheduledShifts);
        }

        long totalLong = (long) baseSalary + commissionAmount - deductionLong;
        if (totalLong < 0 || totalLong > Integer.MAX_VALUE) {
            throw new IllegalStateException("Tổng tiền lương vượt quá giới hạn lưu trữ.");
        }

        return new Result(baseSalary, (int) commissionAmount, (int) deductionLong, (int) totalLong);
    }
}
