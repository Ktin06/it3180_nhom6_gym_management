package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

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

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.InvoiceLineDraft;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;

/**
 * Kiểm thử tích hợp {@code DELETE /api/v1/invoices/{invoiceId}/promotion} và hoàn tiền không trả lượt
 * (F14 T030, UC-F14.5, US-F14.5.1, AC-F14.5.1-01 đến -03, -06, -07; -04 và -05 chờ T045).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class InvoicePromotionRemoveIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired InvoiceService invoiceService;

    SaleFixtures sale;
    Long cn01;
    Long receptionist;
    Long manager;
    Long memberId;
    Long productId;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("""
            TRUNCATE TABLE audit_logs, payments, invoice_items, invoices, promotions, products
            RESTART IDENTITY CASCADE""");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        receptionist = sale.staff("lt.ipr@example.com", UserRole.RECEPTIONIST, cn01);
        manager = sale.staff("ql.ipr@example.com", UserRole.BRANCH_MANAGER, cn01);
        memberId = sale.member("HV814501", "0988140501", cn01, "ACTIVE");
        productId = jdbc.queryForObject(
            "INSERT INTO products (sku, name, price, unit, status) VALUES ('SP-REM', 'SP', 2000000, 'Hộp', 'ACTIVE') RETURNING id",
            Long.class);
        jdbc.update(
            "INSERT INTO inventories (branch_id, product_id, quantity) VALUES (?, ?, 100)",
            cn01, productId);
    }

    private Long promo(String code, String type, int value, Integer maxDiscount, int usedCount) {
        return jdbc.queryForObject("""
            INSERT INTO promotions (branch_id, code, type, value, max_discount, start_at, end_at, usage_limit, used_count, status)
            VALUES (?, ?, ?, ?, ?, '2026-12-01T00:00:00+07:00', '2026-12-31T23:59:00+07:00', 100, ?, 'ACTIVE')
            RETURNING id""", Long.class, cn01, code, type, value, maxDiscount, usedCount);
    }

    private Invoice counterInvoice() {
        return invoiceService.createCounterInvoice(receptionist, cn01, null,
            List.of(InvoiceLineDraft.product(productId, "SP", 2_000_000, 1)));
    }

    @Test
    @DisplayName("TC-F14.5.1-01a, TC-F14.5.1-02a: gỡ mã khỏi hóa đơn chờ → discount=0, total=subtotal, usedCount -1; áp mã khác thành công")
    void removePromotionRestoresTotalsAndAllowsReapply() throws Exception {
        Long heId = promo("HE2026", "PERCENT", 10, 150_000, 40);
        Long giamId = promo("GIAM50K", "FIXED", 50_000, null, 0);
        Invoice inv = counterInvoice();

        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"HE2026"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(150_000));
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, heId))
            .isEqualTo(41);

        mvc.perform(delete("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.promotionId").doesNotExist())
            .andExpect(jsonPath("$.promotionCode").doesNotExist())
            .andExpect(jsonPath("$.discount").value(0))
            .andExpect(jsonPath("$.total").value(2_000_000))
            .andExpect(jsonPath("$.items[0].discountAmount").value(0));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, heId))
            .isEqualTo(40);

        // Áp mã khác sau khi gỡ
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"GIAM50K"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.promotionId").value(giamId))
            .andExpect(jsonPath("$.discount").value(50_000))
            .andExpect(jsonPath("$.total").value(1_950_000));
    }

    @Test
    @DisplayName("TC-F14.5.1-03a: gỡ mã trên hóa đơn PAID hoặc hóa đơn PENDING chưa có mã → 422 đúng câu thông báo")
    void removeInvalidStatusOrWithoutPromotionReturns422() throws Exception {
        promo("HE2026", "FIXED", 50_000, null, 0);
        Invoice pendingNoPromo = counterInvoice();
        mvc.perform(delete("/api/v1/invoices/{id}/promotion", pendingNoPromo.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Hóa đơn chưa áp mã khuyến mãi."));

        Invoice paidWithPromo = counterInvoice();
        mvc.perform(post("/api/v1/invoices/{id}/promotion", paidWithPromo.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"HE2026"}"""))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/invoices/{id}/payments", paidWithPromo.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"method":"CASH"}"""))
            .andExpect(status().isOk());

        mvc.perform(delete("/api/v1/invoices/{id}/promotion", paidWithPromo.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chỉ gỡ mã khỏi hóa đơn đang chờ thanh toán."));
    }

    @Test
    @DisplayName("TC-F14.5.1-06a: gỡ mã đã bị ngừng (INACTIVE) khỏi hóa đơn chờ vẫn trả 200 và giảm used_count")
    void removeDeactivatedPromotionStillReleasesUsage() throws Exception {
        Long promoId = promo("DEACT1", "FIXED", 50_000, null, 5);
        Invoice inv = counterInvoice();

        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"DEACT1"}"""))
            .andExpect(status().isOk());
        jdbc.update("UPDATE promotions SET status = 'INACTIVE' WHERE id = ?", promoId);

        mvc.perform(delete("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(0));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(5);
    }

    @Test
    @DisplayName("TC-F14.5.1-07a: hoàn tiền hóa đơn PAID đã áp mã → hóa đơn REFUNDED, used_count giữ nguyên (không trả lượt)")
    void refundPaidInvoiceDoesNotReleasePromotionUsage() throws Exception {
        Long promoId = promo("NOFREE", "FIXED", 50_000, null, 40);
        Long pkgId = sale.pkg("PKREF14", "TIME", null, 500_000, cn01, "ACTIVE");
        Invoice inv = invoiceService.createCounterInvoice(receptionist, cn01, memberId,
            List.of(InvoiceLineDraft.packageLine(pkgId)));

        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"NOFREE"}"""))
            .andExpect(status().isOk());

        mvc.perform(post("/api/v1/invoices/{id}/payments", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"method":"CASH"}"""))
            .andExpect(status().isOk());

        mvc.perform(post("/api/v1/invoices/{id}/refund", inv.getId())
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"refundReason":"Khách đổi ý"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REFUNDED"));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(41);
    }
}
