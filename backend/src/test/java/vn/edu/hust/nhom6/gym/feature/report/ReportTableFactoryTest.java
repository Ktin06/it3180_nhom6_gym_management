package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ClassReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.ExportFormat;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportBranchDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportHeader;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportScopeType;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportType;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.RetentionRow;
import vn.edu.hust.nhom6.gym.feature.report.dto.RevenueTotals;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.TrainerReportRow;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportExcelWriter;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportExportService;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportPdfWriter;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.Column;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTable.ColumnType;
import vn.edu.hust.nhom6.gym.feature.report.export.ReportTableFactory;

/**
 * Kiểm thử đơn vị cho {@link ReportTableFactory}, {@link ReportExcelWriter}, {@link ReportPdfWriter},
 * {@link ReportType} và {@link ExportFormat} (T035, US-F16.5.1).
 */
class ReportTableFactoryTest {
    private static final ReportBranchDto CN01 = new ReportBranchDto(1L, "CN01", "Chi nhánh Bách Khoa");
    private static final ReportHeader HEADER = new ReportHeader(
        ReportScopeType.BRANCH,
        CN01,
        LocalDate.of(2026, 11, 1),
        LocalDate.of(2026, 11, 30),
        OffsetDateTime.of(2026, 12, 2, 3, 15, 0, 0, ZoneOffset.UTC)); // 10:15 02/12/2026 giờ VN

    private final ReportTableFactory factory = new ReportTableFactory();
    private final ReportExcelWriter excelWriter = new ReportExcelWriter();
    private final ReportPdfWriter pdfWriter = new ReportPdfWriter();

    @Test
    @DisplayName("TC-F16.5.1-03b: dựng ReportTable đúng cột, thứ tự, dòng tổng và ghi chú pendingWindow cho cả 4 DTO")
    void buildsTablesForAllFourReports() {
        PackageReportDto pkgDto = PackageReportDto.of(HEADER,
            List.of(
                new PackageReportRow(7L, "PT10", "PT 10 buổi", PackageType.PT, 1, 3_000_000, 0, 3_000_000),
                new PackageReportRow(1L, "GYM1M", "Gym 1 tháng", PackageType.TIME, 2, 1_000_000, 50_000, 950_000)),
            new RevenueTotals(3_950_000, 60_000, 200_000, 4_210_000));

        ReportTable pkgTable = factory.fromPackages(pkgDto, "Nguyễn Văn Quản Lý");
        assertThat(pkgTable.title()).isEqualTo("Báo cáo doanh thu theo gói");
        assertThat(pkgTable.columns()).extracting(Column::label)
            .containsExactly("Mã gói", "Tên gói", "Loại gói", "Số lượt bán", "Trước giảm", "Giảm giá", "Doanh thu");
        assertThat(pkgTable.rows()).hasSize(2);
        assertThat(pkgTable.rows().get(0)).containsExactly(
            "PT10", "PT 10 buổi", "Huấn luyện cá nhân", 1L, 3_000_000L, 0L, 3_000_000L);
        assertThat(pkgTable.summaryRows()).hasSize(4);
        assertThat(pkgTable.summaryRows().get(0).cells().get(0)).isEqualTo("Gói tập");
        assertThat(pkgTable.summaryRows().get(0).cells().get(6)).isEqualTo(3_950_000L);
        assertThat(pkgTable.summaryRows().get(3).cells().get(0)).isEqualTo("Tổng cộng");
        assertThat(pkgTable.summaryRows().get(3).cells().get(6)).isEqualTo(4_210_000L);
        assertThat(pkgTable.summaryRows().get(3).emphasized()).isTrue();
        assertThat(pkgTable.notes()).isEmpty();

        TrainerReportDto trainerDto = TrainerReportDto.of(HEADER,
            List.of(new TrainerReportRow(4L, "NV004", "Trần Văn An", 5, 1, 1, 150_000, 3, 20)));
        ReportTable trainerTable = factory.fromTrainers(trainerDto, "Nguyễn Văn Quản Lý");
        assertThat(trainerTable.title()).isEqualTo("Báo cáo theo huấn luyện viên");
        assertThat(trainerTable.columns()).extracting(Column::label)
            .containsExactly("Mã NV", "Họ tên", "PT đã dạy", "HV vắng", "Chưa xác nhận", "Hoa hồng",
                "Buổi lớp đã dạy", "Lượt đến lớp");
        assertThat(trainerTable.columns().get(5).type()).isEqualTo(ColumnType.MONEY);
        assertThat(trainerTable.rows()).singleElement().asList()
            .containsExactly("NV004", "Trần Văn An", 5L, 1L, 1L, 150_000L, 3L, 20L);

        ClassReportDto classDto = ClassReportDto.of(HEADER,
            List.of(new ClassReportRow(2L, "Yoga buổi sáng", 4, 1, 80, 60, 45, 5,
                new BigDecimal("75.0"), new BigDecimal("90.0"))));
        ReportTable classTable = factory.fromClasses(classDto, "Chủ chuỗi");
        assertThat(classTable.title()).isEqualTo("Báo cáo theo lớp");
        assertThat(classTable.columns()).extracting(Column::label)
            .containsExactly("Loại lớp", "Số buổi", "Buổi bị hủy", "Tổng chỗ", "Lượt đặt", "Có mặt", "Vắng",
                "Tỷ lệ lấp đầy", "Tỷ lệ có mặt");
        assertThat(classTable.rows()).singleElement().asList()
            .containsExactly("Yoga buổi sáng", 4L, 1L, 80L, 60L, 45L, 5L,
                new BigDecimal("75.0"), new BigDecimal("90.0"));

        RetentionReportDto retentionPending = RetentionReportDto.of(HEADER, 30, true,
            List.of(
                new RetentionRow(PackageType.TIME, 4, 3, new BigDecimal("75.0")),
                new RetentionRow(PackageType.SESSION, 0, 0, null),
                new RetentionRow(PackageType.PT, 2, 1, new BigDecimal("50.0"))),
            new RetentionRow(null, 6, 4, new BigDecimal("66.7")));
        ReportTable retentionTable = factory.fromRetention(retentionPending, "Chủ chuỗi");
        assertThat(retentionTable.title()).isEqualTo("Báo cáo tỷ lệ giữ chân");
        assertThat(retentionTable.columns()).extracting(Column::label)
            .containsExactly("Loại gói", "Số gói hết hạn", "Đã gia hạn", "Tỷ lệ gia hạn");
        assertThat(retentionTable.rows()).hasSize(3);
        assertThat(retentionTable.summaryRows()).singleElement().satisfies(sum -> {
            assertThat(sum.emphasized()).isTrue();
            assertThat(sum.cells()).containsExactly("Tất cả loại gói", 6L, 4L, new BigDecimal("66.7"));
        });
        assertThat(retentionTable.notes()).containsExactly(ReportTableFactory.PENDING_WINDOW_NOTE);

        RetentionReportDto retentionClosed = RetentionReportDto.of(HEADER, 30, false,
            retentionPending.rows(), retentionPending.total());
        assertThat(factory.fromRetention(retentionClosed, "Chủ chuỗi").notes()).isEmpty();
    }

    @Test
    @DisplayName("TC-F16.5.1-01c: Excel ghi đúng kiểu số, phần trăm, ô rỗng cho null, chống formula injection và báo cáo rỗng")
    void excelWriterFormatsNumbersPercentNullAndEmptyReport() throws Exception {
        ClassReportDto dto = ClassReportDto.of(HEADER,
            List.of(
                new ClassReportRow(1L, "Yoga", 4, 1, 80, 60, 45, 5,
                    new BigDecimal("75.0"), new BigDecimal("90.0")),
                new ClassReportRow(2L, "=SUM(A1:A2)", 2, 0, 40, 0, 0, 0,
                    new BigDecimal("0.0"), null)));

        byte[] bytes = excelWriter.write(factory.fromClasses(dto, "Nguyễn Văn Quản Lý"));
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Báo cáo theo lớp");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Chi nhánh Bách Khoa (CN01)");
            assertThat(sheet.getRow(2).getCell(1).getStringCellValue()).isEqualTo("01/11/2026 – 30/11/2026");
            assertThat(sheet.getRow(3).getCell(1).getStringCellValue()).isEqualTo("Nguyễn Văn Quản Lý");
            assertThat(sheet.getRow(4).getCell(1).getStringCellValue()).isEqualTo("02/12/2026 10:15");

            // Dòng dữ liệu 1 (row 7): Yoga
            Cell sessionsCell = sheet.getRow(7).getCell(1);
            assertThat(sessionsCell.getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(sessionsCell.getNumericCellValue()).isEqualTo(4.0);
            assertThat(sessionsCell.getCellStyle().getDataFormatString()).isEqualTo("#,##0");

            Cell fillRateCell = sheet.getRow(7).getCell(7);
            assertThat(fillRateCell.getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(fillRateCell.getNumericCellValue()).isEqualTo(75.0);
            assertThat(fillRateCell.getCellStyle().getDataFormatString()).isEqualTo("0.0\"%\"");

            // Dòng dữ liệu 2 (row 8): công thức bị vô hiệu hóa, tỷ lệ có mặt null là ô rỗng
            assertThat(sheet.getRow(8).getCell(0).getStringCellValue()).isEqualTo("'=SUM(A1:A2)");
            assertThat(sheet.getRow(8).getCell(8).getCellType()).isEqualTo(CellType.BLANK);
        }

        // Báo cáo rỗng vẫn sinh file có phần đầu và thông báo A1
        ClassReportDto empty = ClassReportDto.of(HEADER, List.of());
        byte[] emptyBytes = excelWriter.write(factory.fromClasses(empty, "Chủ chuỗi"));
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(emptyBytes))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(7).getCell(0).getStringCellValue()).isEqualTo(ReportTable.EMPTY_MESSAGE);
        }
    }

    @Test
    @DisplayName("TC-F16.5.1-02b: PDF nhúng font tiếng Việt có dấu đúng, có ghi chú pendingWindow và báo cáo rỗng")
    void pdfWriterEmbedsVietnameseAndNotes() throws Exception {
        RetentionReportDto dto = RetentionReportDto.of(HEADER, 30, true,
            List.of(
                new RetentionRow(PackageType.TIME, 4, 3, new BigDecimal("75.0")),
                new RetentionRow(PackageType.SESSION, 0, 0, null),
                new RetentionRow(PackageType.PT, 2, 1, new BigDecimal("50.0"))),
            new RetentionRow(null, 6, 4, new BigDecimal("66.7")));

        byte[] pdf = pdfWriter.write(factory.fromRetention(dto, "Trần Thị Quản Lý"));
        String text = extractPdfText(pdf);
        assertThat(text)
            .contains("Báo cáo tỷ lệ giữ chân")
            .contains("Chi nhánh Bách Khoa (CN01)")
            .contains("01/11/2026 – 30/11/2026")
            .contains("Trần Thị Quản Lý")
            .contains("02/12/2026 10:15")
            .contains("Theo thời gian")
            .contains("75,0%")
            .contains("Tất cả loại gói")
            .contains("66,7%")
            .contains(ReportTableFactory.PENDING_WINDOW_NOTE);

        byte[] emptyPdf = pdfWriter.write(factory.fromTrainers(TrainerReportDto.of(HEADER, List.of()), "Chủ chuỗi"));
        assertThat(extractPdfText(emptyPdf))
            .contains("Báo cáo theo huấn luyện viên")
            .contains(ReportTable.EMPTY_MESSAGE);
    }

    @Test
    @DisplayName("TC-F16.5.1-04b: phân tích ReportType và ExportFormat từ chối giá trị sai hoặc rỗng đúng câu đặc tả")
    void parsesAndRejectsInvalidTypeAndFormat() {
        assertThat(ReportType.parse("packages")).isEqualTo(ReportType.PACKAGES);
        assertThat(ReportType.parse("trainers")).isEqualTo(ReportType.TRAINERS);
        assertThat(ReportType.parse("classes")).isEqualTo(ReportType.CLASSES);
        assertThat(ReportType.parse("retention")).isEqualTo(ReportType.RETENTION);
        assertThat(ExportFormat.parse("xlsx")).isEqualTo(ExportFormat.XLSX);
        assertThat(ExportFormat.parse("pdf")).isEqualTo(ExportFormat.PDF);

        assertThatThrownBy(() -> ReportType.parse("products"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Loại báo cáo không hợp lệ.");
        assertThatThrownBy(() -> ReportType.parse(" "))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Loại báo cáo không hợp lệ.");

        assertThatThrownBy(() -> ExportFormat.parse("csv"))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Định dạng file phải là xlsx hoặc pdf.");
        assertThatThrownBy(() -> ExportFormat.parse(null))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage("Định dạng file phải là xlsx hoặc pdf.");
    }

    @Test
    @DisplayName("TC-F16.5.1-03c: dựng tên file chuẩn BR-F16-11 cho đủ 4 loại × 2 định dạng và xuất được Excel/PDF đủ 4 loại")
    void buildsFilenamesAndRendersAllFourTypesInExcelAndPdf() throws Exception {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);

        assertThat(ReportExportService.buildFilename(ReportType.PACKAGES, "CN01", from, to, ExportFormat.XLSX))
            .isEqualTo("bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx");
        assertThat(ReportExportService.buildFilename(ReportType.TRAINERS, "CN01", from, to, ExportFormat.PDF))
            .isEqualTo("bao-cao-theo-huan-luyen-vien-CN01-2026-11-01-2026-11-30.pdf");
        assertThat(ReportExportService.buildFilename(ReportType.CLASSES, "CN02", from, to, ExportFormat.PDF))
            .isEqualTo("bao-cao-theo-lop-CN02-2026-11-01-2026-11-30.pdf");
        assertThat(ReportExportService.buildFilename(ReportType.RETENTION, "CN02", from, to, ExportFormat.XLSX))
            .isEqualTo("bao-cao-giu-chan-CN02-2026-11-01-2026-11-30.xlsx");

        PackageReportDto pkgDto = PackageReportDto.of(HEADER,
            List.of(new PackageReportRow(7L, "PT10", "PT 10 buổi", PackageType.PT, 1, 3_000_000, 0, 3_000_000)),
            new RevenueTotals(3_000_000, 60_000, 200_000, 3_260_000));
        ReportTable pkgTable = factory.fromPackages(pkgDto, "Nguyễn Văn Quản Lý");

        byte[] pkgXlsx = excelWriter.write(pkgTable);
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(pkgXlsx))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(7).getCell(6).getNumericCellValue()).isEqualTo(3_000_000.0);
            assertThat(sheet.getRow(11).getCell(0).getStringCellValue()).isEqualTo("Tổng cộng");
            assertThat(sheet.getRow(11).getCell(6).getNumericCellValue()).isEqualTo(3_260_000.0);
        }

        byte[] pkgPdf = pdfWriter.write(pkgTable);
        assertThat(extractPdfText(pkgPdf))
            .contains("Báo cáo doanh thu theo gói")
            .contains("PT 10 buổi")
            .contains("3.000.000 đ")
            .contains("Tổng cộng")
            .contains("3.260.000 đ");

        TrainerReportDto trainerDto = TrainerReportDto.of(HEADER,
            List.of(new TrainerReportRow(4L, "NV004", "Trần Văn An", 5, 1, 1, 150_000, 3, 20)));
        ReportTable trainerTable = factory.fromTrainers(trainerDto, "Chủ chuỗi");
        assertThat(excelWriter.write(trainerTable)).isNotEmpty();
        assertThat(extractPdfText(pdfWriter.write(trainerTable)))
            .contains("Báo cáo theo huấn luyện viên")
            .contains("Trần Văn An")
            .contains("150.000 đ");
    }

    private static String extractPdfText(byte[] pdfBytes) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(extractor.getTextFromPage(page)).append('\n');
            }
        }
        return sb.toString();
    }
}
