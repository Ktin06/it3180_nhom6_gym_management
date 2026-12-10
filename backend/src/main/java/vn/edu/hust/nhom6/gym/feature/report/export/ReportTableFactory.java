package vn.edu.hust.nhom6.gym.feature.report.export;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Component;

import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportBranchDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportType;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.RevenueTotals;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportRow;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Column;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.ColumnType;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Metadata;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.SummaryRow;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver;

/**
 * Chuyển đổi bốn DTO báo cáo của {@code ReportService} sang mô hình {@link ReportTable} dùng chung
 * cho xuất Excel và PDF (T037, research R7, BR-F16-11).
 */
@Component
public class ReportTableFactory {
    public static final String PENDING_WINDOW_NOTE =
        "Hội viên còn tới 30 ngày sau ngày hết hạn để gia hạn, tỷ lệ của kỳ này có thể còn tăng.";

    /** Bảng doanh thu theo gói kèm 3 dòng tổng theo loại và Tổng cộng (UC-F16.1, BR-F16-04, BR-F16-05). */
    public ReportTable fromPackages(PackageReportDto dto, String exportedBy) {
        Metadata meta = metadata(dto.branch(), dto.from(), dto.to(), exportedBy, dto.generatedAt());

        List<Column> columns = List.of(
            new Column("Mã gói", ColumnType.TEXT, 1.2f),
            new Column("Tên gói", ColumnType.TEXT, 2.5f),
            new Column("Loại gói", ColumnType.TEXT, 1.8f),
            new Column("Số lượt bán", ColumnType.NUMBER, 1.1f),
            new Column("Trước giảm", ColumnType.MONEY, 1.5f),
            new Column("Giảm giá", ColumnType.MONEY, 1.3f),
            new Column("Doanh thu", ColumnType.MONEY, 1.6f));

        List<List<Object>> rows = new ArrayList<>(dto.rows().size());
        for (PackageReportRow r : dto.rows()) {
            rows.add(row(
                r.packageCode(),
                r.packageName(),
                packageTypeLabel(r.packageType()),
                r.quantity(),
                r.grossAmount(),
                r.discountAmount(),
                r.revenue()));
        }

        RevenueTotals totals = dto.totals();
        List<SummaryRow> summaries = List.of(
            packageSummary("Gói tập", totals.packageRevenue(), false),
            packageSummary("Bán hàng", totals.productRevenue(), false),
            packageSummary("Phí chuyển nhượng", totals.transferFeeRevenue(), false),
            packageSummary("Tổng cộng", totals.total(), true));

        return new ReportTable(
            ReportType.PACKAGES.title(),
            "Doanh thu theo gói",
            meta,
            columns,
            rows,
            summaries,
            List.of());
    }

    /** Bảng hoạt động và hoa hồng huấn luyện viên (UC-F16.2, BR-F16-06, BR-F16-07). */
    public ReportTable fromTrainers(TrainerReportDto dto, String exportedBy) {
        Metadata meta = metadata(dto.branch(), dto.from(), dto.to(), exportedBy, dto.generatedAt());

        List<Column> columns = List.of(
            new Column("Mã NV", ColumnType.TEXT, 1.1f),
            new Column("Họ tên", ColumnType.TEXT, 2.3f),
            new Column("PT đã dạy", ColumnType.NUMBER, 1.0f),
            new Column("HV vắng", ColumnType.NUMBER, 1.0f),
            new Column("Chưa xác nhận", ColumnType.NUMBER, 1.2f),
            new Column("Hoa hồng", ColumnType.MONEY, 1.5f),
            new Column("Buổi lớp đã dạy", ColumnType.NUMBER, 1.2f),
            new Column("Lượt đến lớp", ColumnType.NUMBER, 1.2f));

        List<List<Object>> rows = new ArrayList<>(dto.rows().size());
        for (TrainerReportRow r : dto.rows()) {
            rows.add(row(
                r.staffCode(),
                r.fullName(),
                r.ptDone(),
                r.ptNoShow(),
                r.ptUnconfirmed(),
                r.commission(),
                r.classSessions(),
                r.classAttendances()));
        }

        return new ReportTable(
            ReportType.TRAINERS.title(),
            "Theo huấn luyện viên",
            meta,
            columns,
            rows,
            List.of(),
            List.of());
    }

    /** Bảng mức lấp đầy và tỷ lệ có mặt theo loại lớp (UC-F16.3, BR-F16-08). */
    public ReportTable fromClasses(ClassReportDto dto, String exportedBy) {
        Metadata meta = metadata(dto.branch(), dto.from(), dto.to(), exportedBy, dto.generatedAt());

        List<Column> columns = List.of(
            new Column("Loại lớp", ColumnType.TEXT, 2.0f),
            new Column("Số buổi", ColumnType.NUMBER, 0.9f),
            new Column("Buổi bị hủy", ColumnType.NUMBER, 1.0f),
            new Column("Tổng chỗ", ColumnType.NUMBER, 1.0f),
            new Column("Lượt đặt", ColumnType.NUMBER, 1.0f),
            new Column("Có mặt", ColumnType.NUMBER, 0.9f),
            new Column("Vắng", ColumnType.NUMBER, 0.8f),
            new Column("Tỷ lệ lấp đầy", ColumnType.PERCENT, 1.2f),
            new Column("Tỷ lệ có mặt", ColumnType.PERCENT, 1.2f));

        List<List<Object>> rows = new ArrayList<>(dto.rows().size());
        for (ClassReportRow r : dto.rows()) {
            rows.add(row(
                r.classTypeName(),
                r.sessions(),
                r.cancelledSessions(),
                r.capacity(),
                r.bookings(),
                r.attended(),
                r.noShow(),
                r.fillRate(),
                r.attendanceRate()));
        }

        return new ReportTable(
            ReportType.CLASSES.title(),
            "Theo lớp",
            meta,
            columns,
            rows,
            List.of(),
            List.of());
    }

    /** Bảng tỷ lệ giữ chân / tỷ lệ gia hạn kèm dòng tổng và ghi chú pendingWindow (UC-F16.4, BR-F16-09). */
    public ReportTable fromRetention(RetentionReportDto dto, String exportedBy) {
        Metadata meta = metadata(dto.branch(), dto.from(), dto.to(), exportedBy, dto.generatedAt());

        List<Column> columns = List.of(
            new Column("Loại gói", ColumnType.TEXT, 2.4f),
            new Column("Số gói hết hạn", ColumnType.NUMBER, 1.3f),
            new Column("Đã gia hạn", ColumnType.NUMBER, 1.2f),
            new Column("Tỷ lệ gia hạn", ColumnType.PERCENT, 1.3f));

        List<List<Object>> rows = new ArrayList<>(dto.rows().size());
        for (RetentionRow r : dto.rows()) {
            rows.add(row(
                packageTypeLabel(r.packageType()),
                r.expired(),
                r.renewed(),
                r.rate()));
        }

        RetentionRow total = dto.total();
        List<SummaryRow> summaries = List.of(
            new SummaryRow(row("Tất cả loại gói", total.expired(), total.renewed(), total.rate()), true));

        List<String> notes = dto.pendingWindow() ? List.of(PENDING_WINDOW_NOTE) : List.of();

        return new ReportTable(
            ReportType.RETENTION.title(),
            "Tỷ lệ giữ chân",
            meta,
            columns,
            rows,
            summaries,
            notes);
    }

    public static String packageTypeLabel(PackageType type) {
        if (type == null) {
            return "Tất cả loại gói";
        }
        return switch (type) {
            case TIME -> "Theo thời gian";
            case SESSION -> "Theo buổi";
            case PT -> "Huấn luyện cá nhân";
        };
    }

    private static SummaryRow packageSummary(String label, long amount, boolean emphasized) {
        return new SummaryRow(row(label, null, null, null, null, null, amount), emphasized);
    }

    private static Metadata metadata(ReportBranchDto branch, java.time.LocalDate from, java.time.LocalDate to,
            String exportedBy, java.time.OffsetDateTime generatedAt) {
        return new Metadata(
            ReportScopeResolver.displayBranchCode(branch),
            ReportScopeResolver.displayBranchName(branch),
            from,
            to,
            exportedBy,
            generatedAt);
    }

    private static List<Object> row(Object... values) {
        return Arrays.asList(values);
    }
}
