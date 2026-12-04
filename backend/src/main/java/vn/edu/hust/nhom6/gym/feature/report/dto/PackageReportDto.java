package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** Phản hồi API báo cáo doanh thu theo gói (UC-F16.1). */
public record PackageReportDto(
        ReportBranchDto branch,
        LocalDate from,
        LocalDate to,
        OffsetDateTime generatedAt,
        List<PackageReportRow> rows,
        RevenueTotals totals) {

    public static PackageReportDto of(ReportHeader header, List<PackageReportRow> rows, RevenueTotals totals) {
        return new PackageReportDto(
            header.branch(),
            header.from(),
            header.to(),
            header.generatedAt(),
            rows,
            totals);
    }
}
