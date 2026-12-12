package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Phần đầu chung của mọi báo cáo F16/F18 (phạm vi, chi nhánh — rỗng khi toàn chuỗi, kỳ báo cáo, thời điểm xuất). */
public record ReportHeader(
        ReportScopeType scope,
        ReportBranchDto branch,
        LocalDate from,
        LocalDate to,
        OffsetDateTime generatedAt) {
}
