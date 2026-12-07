package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** Phản hồi API báo cáo tỷ lệ giữ chân (tỷ lệ gia hạn, UC-F16.4). */
public record RetentionReportDto(
        ReportBranchDto branch,
        LocalDate from,
        LocalDate to,
        OffsetDateTime generatedAt,
        int renewalWindowDays,
        boolean pendingWindow,
        List<RetentionRow> rows,
        RetentionRow total) {

    public static RetentionReportDto of(ReportHeader header, int renewalWindowDays, boolean pendingWindow,
            List<RetentionRow> rows, RetentionRow total) {
        return new RetentionReportDto(
            header.branch(),
            header.from(),
            header.to(),
            header.generatedAt(),
            renewalWindowDays,
            pendingWindow,
            rows,
            total);
    }
}
