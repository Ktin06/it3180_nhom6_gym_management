package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** Phản hồi API báo cáo theo lớp (UC-F16.3, UC-F18.8). */
public record ClassReportDto(
        ReportScopeType scope,
        ReportBranchDto branch,
        LocalDate from,
        LocalDate to,
        OffsetDateTime generatedAt,
        List<ClassReportRow> rows) {

    public static ClassReportDto of(ReportHeader header, List<ClassReportRow> rows) {
        return new ClassReportDto(
            header.scope(),
            header.branch(),
            header.from(),
            header.to(),
            header.generatedAt(),
            rows);
    }
}
