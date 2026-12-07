package vn.edu.hust.nhom6.gym.feature.report.dto;

/** Thông tin chi nhánh gắn ở phần đầu mọi phản hồi báo cáo F16. */
public record ReportBranchDto(
        Long id,
        String code,
        String name) {
}
