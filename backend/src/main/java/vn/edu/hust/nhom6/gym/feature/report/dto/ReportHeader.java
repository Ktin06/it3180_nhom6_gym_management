package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Phần đầu chung của mọi báo cáo F16 (chi nhánh, kỳ báo cáo, thời điểm xuất). */
public record ReportHeader(
        ReportBranchDto branch,
        LocalDate from,
        LocalDate to,
        OffsetDateTime generatedAt) {
}
