package vn.edu.hust.nhom6.gym.feature.report.dto;

/** Ba dòng tổng theo loại dòng hóa đơn và tổng cộng kỳ (BR-F16-05). */
public record RevenueTotals(
        long packageRevenue,
        long productRevenue,
        long transferFeeRevenue,
        long total) {
}
