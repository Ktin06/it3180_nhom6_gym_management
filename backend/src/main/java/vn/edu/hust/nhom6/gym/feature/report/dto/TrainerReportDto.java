package vn.edu.hust.nhom6.gym.feature.report.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** Phản hồi API báo cáo theo huấn luyện viên (UC-F16.2). */
public record TrainerReportDto(
        ReportBranchDto branch,
        LocalDate from,
        LocalDate to,
        OffsetDateTime generatedAt,
        List<TrainerReportRow> rows) {

    public static TrainerReportDto of(ReportHeader header, List<TrainerReportRow> rows) {
        return new TrainerReportDto(
            header.branch(),
            header.from(),
            header.to(),
            header.generatedAt(),
            rows);
    }
}
