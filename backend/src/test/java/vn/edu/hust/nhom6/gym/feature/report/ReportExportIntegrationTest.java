package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/**
 * Kiểm thử tích hợp API xuất báo cáo Excel và PDF {@code GET /api/v1/reports/{type}/export}
 * (T036, UC-F16.5, US-F16.5.1, BR-F16-01, BR-F16-02, BR-F16-10, BR-F16-11).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ReportExportIntegrationTest {
    private static final String FROM = "2026-11-01";
    private static final String TO = "2026-11-30";
    private static final String XLSX_MEDIA_TYPE =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    ReportFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 10, 15));
        f = new ReportFixtures(jdbc, tokens);
        f.reset();
        jdbc.update("UPDATE staff SET full_name = 'Nguyễn Văn Quản Lý' WHERE user_id = ?", f.managerCn01User);
    }

    @Test
    @DisplayName("TC-F16.5.1-01a: xuất Excel theo gói đúng tên file, phần đầu, ô tiền kiểu số và khớp số API xem")
    void exportPackagesXlsxMatchesViewApi() throws Exception {
        Long gym1m = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");
        Long pt10 = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long water = f.product("NC01", "Nước suối", 30_000);
        Long m1 = f.member(f.cn01, "Hội viên An");

        Long invA = f.invoice(f.cn01, m1, "PAID", 500_000, 0, LocalDateTime.of(2026, 11, 5, 10, 0));
        f.packageInvoiceItem(invA, gym1m, "Gym 1 tháng", 1, 500_000, 0);

        Long invB = f.invoice(f.cn01, m1, "PAID", 500_000, 50_000, LocalDateTime.of(2026, 11, 10, 11, 0));
        f.packageInvoiceItem(invB, gym1m, "Gym 1 tháng", 1, 500_000, 50_000);

        Long invC = f.invoice(f.cn01, m1, "PAID", 3_000_000, 0, LocalDateTime.of(2026, 11, 12, 14, 0));
        f.packageInvoiceItem(invC, pt10, "PT 10 buổi", 1, 3_000_000, 0);

        Long invProduct = f.invoice(f.cn01, null, "PAID", 60_000, 0, LocalDateTime.of(2026, 11, 15, 16, 0));
        f.productInvoiceItem(invProduct, water, "Nước suối", 2, 30_000, 0);

        Long invFee = f.invoice(f.cn01, m1, "PAID", 200_000, 0, LocalDateTime.of(2026, 11, 20, 9, 0));
        f.transferFeeInvoiceItem(invFee, "Phí chuyển nhượng", 200_000, 0);

        MvcResult result = mvc.perform(get("/api/v1/reports/packages/export").with(f.managerCn01())
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk())
            .andExpect(content().contentType(XLSX_MEDIA_TYPE))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"bao-cao-theo-goi-CN01-2026-11-01-2026-11-30.xlsx\""))
            .andReturn();

        byte[] bytes = result.getResponse().getContentAsByteArray();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            Sheet sheet = wb.getSheetAt(0);

            // Phần đầu theo BR-F16-11
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Báo cáo doanh thu theo gói");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).contains("CN01");
            assertThat(sheet.getRow(2).getCell(1).getStringCellValue()).isEqualTo("01/11/2026 – 30/11/2026");
            assertThat(sheet.getRow(3).getCell(1).getStringCellValue()).isEqualTo("Nguyễn Văn Quản Lý");
            assertThat(sheet.getRow(4).getCell(1).getStringCellValue()).isEqualTo("02/12/2026 10:15");

            // Dòng 1: PT10 đứng trước vì doanh thu 3.000.000 > 950.000
            assertThat(sheet.getRow(7).getCell(0).getStringCellValue()).isEqualTo("PT10");
            Cell ptRev = sheet.getRow(7).getCell(6);
            assertThat(ptRev.getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(ptRev.getNumericCellValue()).isEqualTo(3_000_000.0);

            // Dòng 2: GYM1M
            assertThat(sheet.getRow(8).getCell(0).getStringCellValue()).isEqualTo("GYM1M");
            assertThat(sheet.getRow(8).getCell(3).getNumericCellValue()).isEqualTo(2.0);
            assertThat(sheet.getRow(8).getCell(4).getNumericCellValue()).isEqualTo(1_000_000.0);
            assertThat(sheet.getRow(8).getCell(5).getNumericCellValue()).isEqualTo(50_000.0);
            assertThat(sheet.getRow(8).getCell(6).getNumericCellValue()).isEqualTo(950_000.0);

            // 4 dòng tổng theo loại (rows 9..12): Gói tập, Bán hàng, Phí chuyển nhượng, Tổng cộng
            assertThat(sheet.getRow(9).getCell(0).getStringCellValue()).isEqualTo("Gói tập");
            assertThat(sheet.getRow(9).getCell(6).getNumericCellValue()).isEqualTo(3_950_000.0);
            assertThat(sheet.getRow(10).getCell(0).getStringCellValue()).isEqualTo("Bán hàng");
            assertThat(sheet.getRow(10).getCell(6).getNumericCellValue()).isEqualTo(60_000.0);
            assertThat(sheet.getRow(11).getCell(0).getStringCellValue()).isEqualTo("Phí chuyển nhượng");
            assertThat(sheet.getRow(11).getCell(6).getNumericCellValue()).isEqualTo(200_000.0);
            assertThat(sheet.getRow(12).getCell(0).getStringCellValue()).isEqualTo("Tổng cộng");
            Cell grandTotal = sheet.getRow(12).getCell(6);
            assertThat(grandTotal.getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(grandTotal.getNumericCellValue()).isEqualTo(4_210_000.0);
        }
    }

    @Test
    @DisplayName("TC-F16.5.1-02a: xuất PDF theo lớp hiện đúng chữ tiếng Việt có dấu và tỷ lệ khớp API xem")
    void exportClassesPdfRendersVietnameseAndRates() throws Exception {
        Long room = f.room(f.cn01, "Phòng Studio 1", 20);
        Long trainer = f.trainerStaff(f.cn01, "NV010", "Trần Thị Hương", "ACTIVE");
        Long yoga = f.classType("Yoga nâng cao – Buổi sáng");
        Long schedule = f.classSchedule(f.cn01, yoga, trainer, room, 20);

        // 4 buổi kết thúc × 20 chỗ = 80 chỗ; 60 đặt (45 ATTENDED, 5 NO_SHOW, 10 BOOKED) → lấp đầy 75,0%, có mặt 90,0%
        Long[] sessions = new Long[4];
        for (int i = 0; i < 4; i++) {
            LocalDate day = LocalDate.of(2026, 11, 2 + i * 7);
            sessions[i] = f.classSession(schedule, yoga, f.cn01, trainer, room, day,
                day.atTime(8, 0), day.atTime(9, 0), 20, "SCHEDULED");
        }
        int attended = 45;
        int noShow = 5;
        int booked = 10;
        for (int s = 0; s < 4; s++) {
            for (int b = 0; b < 15; b++) {
                Long member = f.member(f.cn01, "HV lớp " + s + "-" + b);
                String status;
                if (attended > 0) {
                    status = "ATTENDED";
                    attended--;
                } else if (noShow > 0) {
                    status = "NO_SHOW";
                    noShow--;
                } else {
                    status = "BOOKED";
                    booked--;
                }
                f.classBooking(sessions[s], member, status);
            }
        }
        assertThat(booked).isZero();

        MvcResult result = mvc.perform(get("/api/v1/reports/classes/export").with(f.managerCn01())
                .param("format", "pdf")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"bao-cao-theo-lop-CN01-2026-11-01-2026-11-30.pdf\""))
            .andReturn();

        String text = extractPdfText(result.getResponse().getContentAsByteArray());
        assertThat(text)
            .contains("Báo cáo theo lớp")
            .contains("Yoga nâng cao – Buổi sáng")
            .contains("Nguyễn Văn Quản Lý")
            .contains("01/11/2026 – 30/11/2026")
            .contains("75,0%")
            .contains("90,0%");
    }

    @ParameterizedTest
    @CsvSource({
        "packages,  xlsx, theo-goi,             application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "packages,  pdf,  theo-goi,             application/pdf",
        "trainers,  xlsx, theo-huan-luyen-vien, application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "trainers,  pdf,  theo-huan-luyen-vien, application/pdf",
        "classes,   xlsx, theo-lop,             application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "classes,   pdf,  theo-lop,             application/pdf",
        "retention, xlsx, giu-chan,             application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "retention, pdf,  giu-chan,             application/pdf"
    })
    @DisplayName("TC-F16.5.1-03a: xuất đủ 4 loại báo cáo ở cả 2 định dạng trả 200, đúng Content-Type và tên file")
    void exportsAllFourTypesInBothFormats(String type, String format, String slug, String expectedContentType)
            throws Exception {
        String expectedFilename = "bao-cao-" + slug + "-CN02-" + FROM + "-" + TO + "." + format;

        MvcResult result = mvc.perform(get("/api/v1/reports/{type}/export", type).with(f.owner())
                .param("format", format)
                .param("from", FROM)
                .param("to", TO)
                .param("branchId", String.valueOf(f.cn02)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(expectedContentType))
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + expectedFilename + "\""))
            .andReturn();

        byte[] content = result.getResponse().getContentAsByteArray();
        assertThat(content).isNotEmpty();

        if ("pdf".equals(format)) {
            assertThat(extractPdfText(content)).contains("Chủ chuỗi");
        } else {
            try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(content))) {
                assertThat(wb.getSheetAt(0).getRow(3).getCell(1).getStringCellValue()).isEqualTo("Chủ chuỗi");
            }
        }
    }

    @Test
    @DisplayName("TC-F16.5.1-04a: định dạng csv, thiếu format hoặc loại báo cáo products trả 400 đúng thông báo")
    void invalidTypeOrFormatReturns400() throws Exception {
        mvc.perform(get("/api/v1/reports/packages/export").with(f.managerCn01())
                .param("format", "csv")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Định dạng file phải là xlsx hoặc pdf."));

        mvc.perform(get("/api/v1/reports/packages/export").with(f.managerCn01())
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Định dạng file phải là xlsx hoặc pdf."));

        mvc.perform(get("/api/v1/reports/products/export").with(f.managerCn01())
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Loại báo cáo không hợp lệ."));
    }

    @Test
    @DisplayName("TC-F16.5.1-05a: phân quyền vai trò, chi nhánh và giới hạn kỳ áp dụng đầy đủ cho API xuất")
    void accessControlAndPeriodValidationApplyToExport() throws Exception {
        mvc.perform(get("/api/v1/reports/packages/export").with(f.receptionist())
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.detail").value("Bạn không có quyền thực hiện thao tác này."));

        mvc.perform(get("/api/v1/reports/packages/export").with(f.trainer())
                .param("format", "pdf")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/reports/packages/export").with(f.memberRole())
                .param("format", "pdf")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/reports/packages/export")
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isUnauthorized());

        // BR-F18-12: chủ chuỗi bỏ trống branchId xuất báo cáo toàn chuỗi ("Toàn chuỗi")
        MvcResult chainResult = mvc.perform(get("/api/v1/reports/packages/export").with(f.owner())
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk())
            .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"bao-cao-theo-goi-toan-chuoi-" + FROM + "-" + TO + ".xlsx\""))
            .andReturn();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(chainResult.getResponse().getContentAsByteArray()))) {
            assertThat(wb.getSheetAt(0).getRow(1).getCell(1).getStringCellValue()).isEqualTo("Toàn chuỗi");
        }

        mvc.perform(get("/api/v1/reports/packages/export").with(f.owner())
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO)
                .param("branchId", "999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Không tìm thấy chi nhánh."));

        // Kỳ 01/01/2025–30/11/2026 = 699 ngày > 366 ngày
        mvc.perform(get("/api/v1/reports/packages/export").with(f.managerCn01())
                .param("format", "xlsx")
                .param("from", "2025-01-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Kỳ báo cáo tối đa 366 ngày."));
    }

    @Test
    @DisplayName("TC-F16.1.2-06b: gọi API xuất file không thay đổi dữ liệu nghiệp vụ và không ghi audit_logs")
    void exportApiIsStrictlyReadOnly() throws Exception {
        List<String> tables = List.of(
            "invoices", "invoice_items", "memberships", "pt_sessions",
            "class_sessions", "class_bookings", "audit_logs");
        Map<String, Long> before = new LinkedHashMap<>();
        for (String table : tables) {
            before.put(table, f.sale.count(table));
        }

        mvc.perform(get("/api/v1/reports/packages/export").with(f.managerCn01())
                .param("format", "xlsx")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk());

        mvc.perform(get("/api/v1/reports/classes/export").with(f.managerCn01())
                .param("format", "pdf")
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk());

        Map<String, Long> after = new LinkedHashMap<>();
        for (String table : tables) {
            after.put(table, f.sale.count(table));
        }
        assertThat(after).isEqualTo(before);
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
