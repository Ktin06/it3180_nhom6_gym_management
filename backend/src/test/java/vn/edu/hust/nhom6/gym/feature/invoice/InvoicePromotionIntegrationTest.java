package vn.edu.hust.nhom6.gym.feature.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PackageInvoiceDto;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PortalInvoiceDto;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceSource;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.invoice.service.PortalInvoiceService;
import vn.edu.hust.nhom6.gym.feature.memberportal.PortalFixtures;
import vn.edu.hust.nhom6.gym.feature.memberportal.PortalFixtures.MemberAccount;

/**
 * Kiểm thử tích hợp phần F5/F7 phối hợp với F14 (T044–T045, S3-48):
 * <ul>
 *   <li>{@code GET /api/v1/invoices/{id}} trả {@code promotionCode} và {@code GET /api/v1/invoices/{id}/pdf}
 *       in mã giảm giá (AC-F14.4.1-19, BR-F14-15).</li>
 *   <li>{@code PUT /api/v1/invoices/{id}/cancel} và {@link PortalInvoiceService#cancelExpired()} trả lượt dùng mã
 *       khi hủy hóa đơn chờ (AC-F14.5.1-04, AC-F14.5.1-05, BR-F14-07).</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class InvoicePromotionIntegrationTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 10, 0);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired InvoiceService invoiceService;
    @Autowired PortalInvoiceService portalInvoices;

    SaleFixtures f;
    PortalFixtures portal;
    Long receptionist;
    MemberAccount memberAn;
    Long memberBinh;
    Long pkgPt;
    Long pkgTime;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW);
        f = new SaleFixtures(jdbc, tokens);
        f.reset();
        jdbc.execute("""
            TRUNCATE TABLE audit_logs, payments, invoice_items, invoices, promotions
            RESTART IDENTITY CASCADE""");
        portal = new PortalFixtures(jdbc);
        portal.resetTtl();

        receptionist = f.staff("lt.f5f14@example.com", UserRole.RECEPTIONIST, f.cn01);
        memberAn = portal.memberAccount("HV846001", "0912846001", f.cn01, "ACTIVE");
        memberBinh = f.member("HV846002", "0912846002", f.cn01, "ACTIVE");
        pkgPt = f.pkg("PT_F14", "PT", 10, 2_000_000, f.cn01, "ACTIVE");
        pkgTime = f.pkg("TIME_F14", "TIME", null, 1_000_000, f.cn01, "ACTIVE");
    }

    private Long promo(String code, String type, int value, Integer maxDiscount, Integer usageLimit, int usedCount) {
        return jdbc.queryForObject("""
            INSERT INTO promotions (branch_id, code, type, value, max_discount, min_amount,
                                    start_at, end_at, usage_limit, used_count, status)
            VALUES (?, ?, ?, ?, ?, NULL, '2026-12-01T00:00:00+07:00'::timestamptz,
                    '2026-12-31T23:59:00+07:00'::timestamptz, ?, ?, 'ACTIVE')
            RETURNING id""",
            Long.class, f.cn01, code, type, value, maxDiscount, usageLimit, usedCount);
    }

    private void applyPromotion(Long invoiceId, String code) throws Exception {
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invoiceId)
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"" + code + "\"}"))
            .andExpect(status().isOk());
    }

    private static String extractPdfText(byte[] pdfBytes) throws IOException {
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                text.append(extractor.getTextFromPage(page)).append('\n');
            }
            return text.toString();
        }
    }

    @Test
    @DisplayName("TC-F14.4.1-19a: Chi tiết hóa đơn trả promotionCode và PDF in mã giảm giá; hóa đơn không mã để trống promotionCode")
    void invoiceDetailAndPdfShowPromotionCodeWhenApplied() throws Exception {
        promo("HE2026", "PERCENT", 10, 150_000, 100, 0);
        PackageInvoiceDto sale = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberAn.memberId(), pkgPt, InvoiceSource.COUNTER);
        applyPromotion(sale.invoiceId(), "HE2026");

        mvc.perform(get("/api/v1/invoices/{id}", sale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.promotionCode").value("HE2026"))
            .andExpect(jsonPath("$.discount").value(150_000))
            .andExpect(jsonPath("$.total").value(1_850_000));

        mvc.perform(post("/api/v1/invoices/{id}/payments", sale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"CASH\"}"))
            .andExpect(status().isOk());

        byte[] pdfWithPromo = mvc.perform(get("/api/v1/invoices/{id}/pdf", sale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();

        String textWithPromo = extractPdfText(pdfWithPromo);
        assertThat(textWithPromo)
            .contains("Giảm giá (HE2026):")
            .contains("150.000 đ");

        // Hóa đơn chưa áp mã: promotionCode là null và PDF chỉ in "Giảm giá:" không có ngoặc
        PackageInvoiceDto plainSale = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberBinh, pkgTime, InvoiceSource.COUNTER);
        mvc.perform(get("/api/v1/invoices/{id}", plainSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.promotionCode").value(nullValue()));

        mvc.perform(post("/api/v1/invoices/{id}/payments", plainSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"CASH\"}"))
            .andExpect(status().isOk());

        byte[] pdfWithoutPromo = mvc.perform(get("/api/v1/invoices/{id}/pdf", plainSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();

        String textWithoutPromo = extractPdfText(pdfWithoutPromo);
        assertThat(textWithoutPromo)
            .contains("Giảm giá:")
            .doesNotContain("Giảm giá (");
    }

    @Test
    @DisplayName("TC-F14.5.1-04a: Hủy hóa đơn chờ tại quầy trả 1 lượt mã, vẫn giữ promotion_id và promotionCode để tra cứu")
    void cancelPendingInvoiceAtCounterReleasesPromotionUsage() throws Exception {
        Long promoId = promo("CUOIDONG", "FIXED", 50_000, null, 1, 0);
        PackageInvoiceDto first = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberAn.memberId(), pkgTime, InvoiceSource.COUNTER);
        applyPromotion(first.invoiceId(), "CUOIDONG");

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(1);

        mvc.perform(put("/api/v1/invoices/{id}/cancel", first.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(0);
        var cancelledRow = jdbc.queryForMap(
            "SELECT promotion_id, discount FROM invoices WHERE id = ?", first.invoiceId());
        assertThat(((Number) cancelledRow.get("promotion_id")).longValue()).isEqualTo(promoId);
        assertThat(((Number) cancelledRow.get("discount")).intValue()).isEqualTo(50_000);

        mvc.perform(get("/api/v1/invoices/{id}", first.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.promotionCode").value("CUOIDONG"));

        // Lượt đã trả nên hóa đơn mới áp lại được mã CUOIDONG
        PackageInvoiceDto second = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberBinh, pkgTime, InvoiceSource.COUNTER);
        applyPromotion(second.invoiceId(), "CUOIDONG");
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(1);

        // Hủy hóa đơn không áp mã vẫn bình thường
        PackageInvoiceDto plain = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberAn.memberId(), pkgPt, InvoiceSource.COUNTER);
        mvc.perform(put("/api/v1/invoices/{id}/cancel", plain.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("TC-F14.5.1-05a: Tác vụ tự hủy hóa đơn cổng hội viên quá hạn trả lượt dùng mã về 0")
    void expiredPortalInvoiceCancelReleasesPromotionUsage() throws Exception {
        Long promoId = promo("CUOIDONG", "FIXED", 50_000, null, 1, 0);
        PortalInvoiceDto portalSale = portalInvoices.createForMember(
            memberAn.userId(), memberAn.memberId(), f.cn01, pkgTime);
        applyPromotion(portalSale.invoiceId(), "CUOIDONG");

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(1);

        clock.setVn(NOW.plusDays(4));
        assertThat(portalInvoices.cancelExpired()).isEqualTo(1);

        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, portalSale.invoiceId()))
            .isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT promotion_id FROM invoices WHERE id = ?", Long.class, portalSale.invoiceId()))
            .isEqualTo(promoId);
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(0);

        // Nhánh cancelExpiredOfMember trong createForMember cũng phải trả lượt khi hội viên tạo đơn mới sau quá hạn
        PortalInvoiceDto secondPortal = portalInvoices.createForMember(
            memberAn.userId(), memberAn.memberId(), f.cn01, pkgTime);
        applyPromotion(secondPortal.invoiceId(), "CUOIDONG");
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(1);

        clock.setVn(NOW.plusDays(8));
        portalInvoices.createForMember(memberAn.userId(), memberAn.memberId(), f.cn01, pkgTime);
        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, secondPortal.invoiceId()))
            .isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(0);
    }

    @Test
    @DisplayName("TC-F14.5.1-04b: Hai luồng hủy đồng thời cùng hóa đơn chờ có mã chỉ trả 1 lượt (chống double-release)")
    void concurrentCancelOfSamePendingInvoiceReleasesPromotionOnce() throws Exception {
        Long promoId = promo("CUOIDONG", "FIXED", 50_000, null, 1, 0);
        PackageInvoiceDto sale = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberAn.memberId(), pkgTime, InvoiceSource.COUNTER);
        applyPromotion(sale.invoiceId(), "CUOIDONG");

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> r1 = pool.submit(() -> cancelWithLatch(sale.invoiceId(), ready, go));
            Future<Integer> r2 = pool.submit(() -> cancelWithLatch(sale.invoiceId(), ready, go));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            go.countDown();

            List<Integer> statuses = List.of(r1.get(15, TimeUnit.SECONDS), r2.get(15, TimeUnit.SECONDS));
            assertThat(statuses.stream().filter(code -> code == 200).count()).isEqualTo(1);
            assertThat(statuses).allSatisfy(code -> assertThat(code).isIn(200, 409, 422));
        } finally {
            pool.shutdownNow();
        }

        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, sale.invoiceId()))
            .isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(0);
    }

    private int cancelWithLatch(Long invoiceId, CountDownLatch ready, CountDownLatch go) throws Exception {
        ready.countDown();
        go.await(5, TimeUnit.SECONDS);
        return mvc.perform(put("/api/v1/invoices/{id}/cancel", invoiceId)
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andReturn().getResponse().getStatus();
    }

    @Test
    @DisplayName("TC-F14.4.1-19c, TC-F14.5.1-04c: Mã đã INACTIVE vẫn hiện trên chi tiết/PDF và vẫn trả lượt khi hủy hóa đơn chờ")
    void inactivePromotionStillDisplaysOnDetailAndPdfAndReleasesOnCancel() throws Exception {
        Long promoId = promo("NGUNGSAU", "FIXED", 50_000, null, 5, 1);

        // Hóa đơn 1 đã áp mã rồi thu tiền -> mã bị chuyển INACTIVE -> chi tiết và PDF vẫn hiện mã
        PackageInvoiceDto paidSale = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberAn.memberId(), pkgTime, InvoiceSource.COUNTER);
        applyPromotion(paidSale.invoiceId(), "NGUNGSAU");

        // Hóa đơn 2 đang chờ có mã NGUNGSAU
        PackageInvoiceDto pendingSale = invoiceService.createPackageInvoice(
            receptionist, f.cn01, memberBinh, pkgTime, InvoiceSource.COUNTER);
        applyPromotion(pendingSale.invoiceId(), "NGUNGSAU");

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(3);

        // Chuyển mã sang INACTIVE sau khi đã áp
        jdbc.update("UPDATE promotions SET status = 'INACTIVE' WHERE id = ?", promoId);

        mvc.perform(post("/api/v1/invoices/{id}/payments", paidSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"CASH\"}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/v1/invoices/{id}", paidSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.promotionCode").value("NGUNGSAU"));

        byte[] pdfBytes = mvc.perform(get("/api/v1/invoices/{id}/pdf", paidSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray();
        assertThat(extractPdfText(pdfBytes)).contains("Giảm giá (NGUNGSAU):");

        // Hủy hóa đơn chờ mang mã INACTIVE vẫn phải trả lượt
        mvc.perform(put("/api/v1/invoices/{id}/cancel", pendingSale.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(2);
    }
}
