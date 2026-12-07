package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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
 * Kiểm thử đồng thời khi áp mã khuyến mãi (F14 T024, BR-F14-12, NF6, AC-F14.4.1-15).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class InvoicePromotionConcurrencyIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired InvoiceService invoiceService;

    SaleFixtures sale;
    Long cn01;
    Long receptionist1;
    Long receptionist2;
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
        receptionist1 = sale.staff("lt1.ipc@example.com", UserRole.RECEPTIONIST, cn01);
        receptionist2 = sale.staff("lt2.ipc@example.com", UserRole.RECEPTIONIST, cn01);
        productId = jdbc.queryForObject(
            "INSERT INTO products (sku, name, price, unit, status) VALUES ('SP-CONC', 'SP', 500000, 'Hộp', 'ACTIVE') RETURNING id",
            Long.class);
    }

    private Long promo(String code, Integer usageLimit) {
        return jdbc.queryForObject("""
            INSERT INTO promotions (branch_id, code, type, value, start_at, end_at, usage_limit, used_count, status)
            VALUES (?, ?, 'FIXED', 50000, '2026-12-01T00:00:00+07:00', '2026-12-31T23:59:00+07:00', ?, 0, 'ACTIVE')
            RETURNING id""", Long.class, cn01, code, usageLimit);
    }

    private Invoice counterInvoice() {
        return invoiceService.createCounterInvoice(receptionist1, cn01, null,
            List.of(InvoiceLineDraft.product(productId, "SP", 500_000, 1)));
    }

    @Test
    @DisplayName("TC-F14.4.1-15a: hai hóa đơn tranh lượt cuối của cùng mã → một 200, một 422 hết lượt, used_count = 1 (NF6)")
    void twoInvoicesRaceForLastPromotionUse() throws Exception {
        Long promoId = promo("LAST1", 1);
        Invoice inv1 = counterInvoice();
        Invoice inv2 = counterInvoice();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> f1 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/invoices/{id}/promotion", inv1.getId())
                        .with(sale.bearer(receptionist1, UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                            {"code":"LAST1"}"""))
                    .andReturn().getResponse().getStatus();
            });
            Future<Integer> f2 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/invoices/{id}/promotion", inv2.getId())
                        .with(sale.bearer(receptionist2, UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                            {"code":"LAST1"}"""))
                    .andReturn().getResponse().getStatus();
            });
            ready.await();
            start.countDown();
            assertThat(List.of(f1.get(), f2.get())).containsExactlyInAnyOrder(200, 422);
        }

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F14.4.1-15b: áp hai mã khác nhau đồng thời vào cùng hóa đơn → chỉ một bên 200, bên kia 409 hoặc 422, used_count bên thua không tăng")
    void twoDifferentPromotionsRaceOnSameInvoice() throws Exception {
        Long p1 = promo("RACEA", 10);
        Long p2 = promo("RACEB", 10);
        Invoice inv = counterInvoice();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> f1 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                        .with(sale.bearer(receptionist1, UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                            {"code":"RACEA"}"""))
                    .andReturn().getResponse().getStatus();
            });
            Future<Integer> f2 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                        .with(sale.bearer(receptionist2, UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                            {"code":"RACEB"}"""))
                    .andReturn().getResponse().getStatus();
            });
            ready.await();
            start.countDown();
            List<Integer> statuses = List.of(f1.get(), f2.get());
            assertThat(statuses).contains(200);
            int other = statuses.get(0) == 200 ? statuses.get(1) : statuses.get(0);
            assertThat(other).isIn(409, 422);
        }

        Long appliedPromoId = jdbc.queryForObject("SELECT promotion_id FROM invoices WHERE id = ?", Long.class, inv.getId());
        Integer u1 = jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, p1);
        Integer u2 = jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, p2);
        assertThat(u1 + u2).isEqualTo(1);
        if (p1.equals(appliedPromoId)) {
            assertThat(u1).isEqualTo(1);
            assertThat(u2).isZero();
        } else {
            assertThat(appliedPromoId).isEqualTo(p2);
            assertThat(u2).isEqualTo(1);
            assertThat(u1).isZero();
        }
    }
}
