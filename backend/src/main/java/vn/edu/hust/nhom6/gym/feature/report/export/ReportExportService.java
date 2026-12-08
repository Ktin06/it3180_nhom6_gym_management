package vn.edu.hust.nhom6.gym.feature.report.export;

import java.time.LocalDate;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ExportFormat;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportType;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportDto;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Điều phối xuất báo cáo nâng cao F16 sang Excel ({@code .xlsx}) và PDF ({@code .pdf})
 * (T040, UC-F16.5, BR-F16-10, BR-F16-11).
 *
 * <p>Gọi lại đúng hàm xem của {@link ReportService} để dùng chung kiểm tra phân quyền, chi nhánh, kỳ
 * và bảo đảm số liệu trong file khớp 100% với API xem.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportExportService {
    private static final String DEFAULT_OWNER_EXPORTER = "Chủ chuỗi";

    private final ReportService reports;
    private final StaffService staff;
    private final ReportTableFactory tableFactory;
    private final ReportExcelWriter excelWriter;
    private final ReportPdfWriter pdfWriter;

    /** Kết quả file đã kết xuất sẵn sàng trả về qua {@code ResponseEntity<byte[]>}. */
    public record ExportedReport(
            byte[] content,
            String filename,
            MediaType mediaType) {
    }

    public ExportedReport export(CurrentUser me, ReportType type, ExportFormat format,
            Long branchId, LocalDate from, LocalDate to) {
        String exportedBy = staff.findFullName(me.userId())
            .filter(name -> !name.isBlank())
            .orElse(DEFAULT_OWNER_EXPORTER);

        ReportTable table = buildTable(me, type, branchId, from, to, exportedBy);
        byte[] content = switch (format) {
            case XLSX -> excelWriter.write(table);
            case PDF -> pdfWriter.write(table);
        };
        String filename = buildFilename(type, table.meta().branchCode(), from, to, format);
        return new ExportedReport(content, filename, format.mediaType());
    }

    private ReportTable buildTable(CurrentUser me, ReportType type, Long branchId,
            LocalDate from, LocalDate to, String exportedBy) {
        return switch (type) {
            case PACKAGES -> {
                PackageReportDto dto = reports.packages(me, branchId, from, to);
                yield tableFactory.fromPackages(dto, exportedBy);
            }
            case TRAINERS -> {
                TrainerReportDto dto = reports.trainers(me, branchId, from, to);
                yield tableFactory.fromTrainers(dto, exportedBy);
            }
            case CLASSES -> {
                ClassReportDto dto = reports.classes(me, branchId, from, to);
                yield tableFactory.fromClasses(dto, exportedBy);
            }
            case RETENTION -> {
                RetentionReportDto dto = reports.retention(me, branchId, from, to);
                yield tableFactory.fromRetention(dto, exportedBy);
            }
        };
    }

    /** Tên file theo BR-F16-11: {@code bao-cao-<loai>-<mã chi nhánh>-<from>-<to>.<xlsx|pdf>}. */
    public static String buildFilename(ReportType type, String branchCode, LocalDate from, LocalDate to,
            ExportFormat format) {
        String safeCode = branchCode == null ? "CN" : branchCode.replaceAll("[^A-Za-z0-9_-]", "");
        return "bao-cao-" + type.fileSlug() + "-" + safeCode + "-" + from + "-" + to + "." + format.extension();
    }
}
