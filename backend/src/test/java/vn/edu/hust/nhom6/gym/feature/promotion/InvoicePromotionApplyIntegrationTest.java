package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PortalInvoiceDto;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.invoice.service.PortalInvoiceService;

/**
 * Kiểm thử tích hợp {@code POST /api/v1/invoices/{invoiceId}/promotion} (F14 T023, UC-F14.4, US-F14.4.1,
 * AC-F14.4.1-01 đến -14, -16, -17, -20 và AC-F14.2.1-04 phần áp mã).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class InvoicePromotionApplyIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired InvoiceService invoiceService;
    @Autowired PortalInvoiceService portalInvoiceService;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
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
        cn02 = sale.cn02;
        receptionist = sale.staff("lt.ipa@example.com", UserRole.RECEPTIONIST, cn01);
        manager = sale.staff("ql.ipa@example.com", UserRole.BRANCH_MANAGER, cn01);
        memberId = sale.member("HV814001", "0988140001", cn01, "ACTIVE");
        productId = jdbc.queryForObject(
            "INSERT INTO products (sku, name, price, unit, status) VALUES ('SP-F14', 'Sản phẩm mẫu', 100000, 'Hộp', 'ACTIVE') RETURNING id",
            Long.class);
        jdbc.update(
            "INSERT INTO inventories (branch_id, product_id, quantity) VALUES (?, ?, 100), (?, ?, 100)",
            cn01, productId, cn02, productId);
    }

    private Long promo(Long branchId, String code, String type, int value, Integer maxDiscount,
            Integer minAmount, String startAt, String endAt, Integer usageLimit, int usedCount, String status) {
        return jdbc.queryForObject("""
            INSERT INTO promotions (branch_id, code, type, value, max_discount, min_amount,
                                    start_at, end_at, usage_limit, used_count, status)
            VALUES (?, ?, ?, ?, ?, ?, ?::timestamptz, ?::timestamptz, ?, ?, ?) RETURNING id""",
            Long.class, branchId, code, type, value, maxDiscount, minAmount,
            startAt, endAt, usageLimit, usedCount, status);
    }

    private Invoice counterProductInvoice(Long branchId, int... amounts) {
        List<InvoiceLineDraft> lines = new ArrayList<>();
        for (int i = 0; i < amounts.length; i++) {
            lines.add(InvoiceLineDraft.product(productId, "Món " + (i + 1), amounts[i], 1));
        }
        return invoiceService.createCounterInvoice(receptionist, branchId, null, lines);
    }

    @Test
    @DisplayName("TC-F14.4.1-01b, TC-F14.4.1-16a: áp mã phần trăm có trần (nhập chữ thường có dấu cách) → 200 giảm 150.000, usedCount +1")
    void applyPercentWithMaxDiscountAndNormalizedInput() throws Exception {
        Long promoId = promo(cn01, "HE2026", "PERCENT", 10, 150_000, 500_000,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 100, 40, "ACTIVE");
        Invoice inv = counterProductInvoice(cn01, 2_000_000);

        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":" he2026 "}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.promotionId").value(promoId))
            .andExpect(jsonPath("$.promotionCode").value("HE2026"))
            .andExpect(jsonPath("$.subtotal").value(2_000_000))
            .andExpect(jsonPath("$.discount").value(150_000))
            .andExpect(jsonPath("$.total").value(1_850_000))
            .andExpect(jsonPath("$.items[0].discountAmount").value(150_000));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isEqualTo(41);
    }

    @Test
    @DisplayName("TC-F14.4.1-02b, TC-F14.4.1-03b: làm tròn xuống 10% của 999.999 = 99.999; mã FIXED 500k trên hóa đơn 300k → total=0 và thu tiền được")
    void applyFloorAndCapAtSubtotalThenPayZero() throws Exception {
        promo(cn01, "PCT10", "PERCENT", 10, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Invoice inv1 = counterProductInvoice(cn01, 999_999);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv1.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"PCT10"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(99_999))
            .andExpect(jsonPath("$.total").value(900_000));

        promo(cn01, "BIG500", "FIXED", 500_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Invoice inv2 = counterProductInvoice(cn01, 300_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv2.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BIG500"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(300_000))
            .andExpect(jsonPath("$.total").value(0));

        // Thu tiền ở F5 với hóa đơn 0 đồng thành công (V9_06)
        mvc.perform(post("/api/v1/invoices/{id}/payments", inv2.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"method":"CASH"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(0));
    }

    @Test
    @DisplayName("TC-F14.4.1-04a, TC-F14.4.1-05a: phân bổ số tiền giảm nhiều dòng theo tỷ lệ và chia phần lẻ đúng BR-F14-05")
    void allocateDiscountAcrossMultipleItemsAndRemainder() throws Exception {
        promo(cn01, "FIX400", "FIXED", 400_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Long ptPkg = sale.pkg("PT10F14", "PT", 10, 3_000_000, cn01, "ACTIVE");
        Invoice invTwoLines = invoiceService.createCounterInvoice(receptionist, cn01, memberId, List.of(
            InvoiceLineDraft.packageLine(ptPkg),
            InvoiceLineDraft.product(productId, "Whey", 1_000_000, 1)));

        mvc.perform(post("/api/v1/invoices/{id}/promotion", invTwoLines.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"FIX400"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(400_000))
            .andExpect(jsonPath("$.items[*].discountAmount", contains(300_000, 100_000)));

        // Phần lẻ: 3 dòng 100.000 giảm 100.000 -> 33.334, 33.333, 33.333
        promo(cn01, "FIX100", "FIXED", 100_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Invoice invThreeLines = counterProductInvoice(cn01, 100_000, 100_000, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invThreeLines.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"FIX100"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[*].discountAmount", contains(33_334, 33_333, 33_333)));
    }

    @Test
    @DisplayName("TC-F14.4.1-06a: biên thời gian 07:59 (422 chưa bắt đầu), 08:00 (200), 20:00 (200), 20:01 (422 hết hạn)")
    void timeWindowBoundaries() throws Exception {
        promo(cn01, "WIN05", "FIXED", 10_000, null, null,
            "2026-12-05T08:00:00+07:00", "2026-12-05T20:00:00+07:00", null, 0, "ACTIVE");

        clock.setVn(LocalDateTime.of(2026, 12, 5, 7, 59));
        Invoice inv1 = counterProductInvoice(cn01, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv1.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"WIN05"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi chưa đến thời gian áp dụng."));

        clock.setVn(LocalDateTime.of(2026, 12, 5, 8, 0));
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv1.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"WIN05"}"""))
            .andExpect(status().isOk());

        clock.setVn(LocalDateTime.of(2026, 12, 5, 20, 0));
        Invoice inv2 = counterProductInvoice(cn01, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv2.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"WIN05"}"""))
            .andExpect(status().isOk());

        clock.setVn(LocalDateTime.of(2026, 12, 5, 20, 1));
        Invoice inv3 = counterProductInvoice(cn01, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv3.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"WIN05"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi đã hết hạn."));
    }

    @Test
    @DisplayName("TC-F14.4.1-07a, TC-F14.4.1-08a, TC-F14.4.1-09a, TC-F14.2.1-04b: kiểm minAmount, hết lượt/không giới hạn, phạm vi chi nhánh, ngừng rồi mở lại")
    void minAmountUsageLimitBranchAndDeactivateGuards() throws Exception {
        promo(cn01, "MIN500", "FIXED", 50_000, null, 500_000,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Invoice invLow = counterProductInvoice(cn01, 499_999);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invLow.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"MIN500"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Hóa đơn chưa đạt giá trị tối thiểu 500.000 đ để dùng mã này."));
        Invoice invExact = counterProductInvoice(cn01, 500_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invExact.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"MIN500"}"""))
            .andExpect(status().isOk());

        // Hết lượt & không giới hạn lượt
        promo(cn01, "FULL3", "FIXED", 10_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 3, 3, "ACTIVE");
        Long unlimId = promo(cn01, "UNLIM", "FIXED", 10_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 500, "ACTIVE");
        Invoice inv3 = counterProductInvoice(cn01, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv3.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"FULL3"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi đã hết lượt sử dụng."));
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv3.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"UNLIM"}"""))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, unlimId))
            .isEqualTo(501);

        // Phạm vi chi nhánh mã (CN02 bị chặn ở CN01, toàn chuỗi áp được)
        promo(cn02, "ONLYCN2", "FIXED", 10_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        promo(null, "ALLCN", "FIXED", 10_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Invoice inv4 = counterProductInvoice(cn01, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv4.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ONLYCN2"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi không áp dụng tại chi nhánh này."));
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv4.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ALLCN"}"""))
            .andExpect(status().isOk());

        // AC-F14.2.1-04b: ngừng mã -> áp bị 422, mở lại -> áp được 200
        Long toggleId = promo(cn01, "TOG1", "FIXED", 10_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        mvc.perform(put("/api/v1/promotions/{id}/deactivate", toggleId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk());
        Invoice inv5 = counterProductInvoice(cn01, 100_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv5.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"TOG1"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi đã ngừng áp dụng."));
        mvc.perform(put("/api/v1/promotions/{id}/activate", toggleId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv5.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"TOG1"}"""))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F14.4.1-10a, TC-F14.4.1-11a, TC-F14.4.1-12a, TC-F14.4.1-13a: mỗi hóa đơn một mã, chặn TRANSFER_FEE, chặn hóa đơn không PENDING/quá hạn F7, bỏ qua discount client")
    void invoiceStateTransferFeeSinglePromoAndServerPrice() throws Exception {
        promo(cn01, "CODEA", "PERCENT", 10, 150_000, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Long codeBId = promo(cn01, "CODEB", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");

        // AC-13 & AC-10: client gửi kèm discount=2000000 bị bỏ qua; áp mã thứ 2 trả 422 và không tăng used_count CODEB
        Invoice inv = counterProductInvoice(cn01, 2_000_000);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"CODEA","discount":2000000,"total":0}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(150_000));

        mvc.perform(post("/api/v1/invoices/{id}/promotion", inv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"CODEB"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Hóa đơn đã áp một mã khuyến mãi. Gỡ mã cũ trước khi áp mã khác."));
        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, codeBId))
            .isZero();

        // AC-11: TRANSFER_FEE -> 422
        Invoice transferInv = invoiceService.createCounterInvoice(receptionist, cn01, memberId,
            List.of(InvoiceLineDraft.transferFee("Phí chuyển nhượng", 200_000)));
        mvc.perform(post("/api/v1/invoices/{id}/promotion", transferInv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"CODEB"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng."));

        // AC-12: hóa đơn PAID -> 422
        Invoice paidInv = counterProductInvoice(cn01, 500_000);
        mvc.perform(post("/api/v1/invoices/{id}/payments", paidInv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"method":"CASH"}"""))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/invoices/{id}/promotion", paidInv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"CODEB"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chỉ áp mã cho hóa đơn đang chờ thanh toán."));

        // AC-12 nhánh 2: hóa đơn MEMBER_PORTAL PENDING đã quá hạn PENDING_INVOICE_TTL_DAYS -> 422
        Long memberUser = sale.staff("hv.exp@example.com", UserRole.MEMBER, null);
        jdbc.update("UPDATE members SET user_id = ? WHERE id = ?", memberUser, memberId);
        Long pkgExp = sale.pkg("PKEXP14", "TIME", null, 500_000, cn01, "ACTIVE");
        PortalInvoiceDto expiredPortal = portalInvoiceService.createForMember(memberUser, memberId, cn01, pkgExp);
        jdbc.update("UPDATE invoices SET created_at = TIMESTAMPTZ '2026-11-01 00:00:00Z' WHERE id = ?",
            expiredPortal.invoiceId());
        mvc.perform(post("/api/v1/invoices/{id}/promotion", expiredPortal.invoiceId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"CODEB"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail")
                .value("Hóa đơn chờ đã quá hạn thanh toán, vui lòng lập hóa đơn mới tại quầy."));
    }

    @Test
    @DisplayName("TC-F14.4.1-14a: huấn luyện viên, hội viên → 403; không token → 401; lễ tân CN01 áp lên hóa đơn CN02 → 404")
    void applyAuthorizationAndBranchScope() throws Exception {
        Long trainer = sale.staff("hlv.ipa@example.com", UserRole.TRAINER, cn01);
        Long memberUser = sale.staff("hv.ipa@example.com", UserRole.MEMBER, null);
        Invoice invCn02 = counterProductInvoice(cn02, 500_000);

        mvc.perform(post("/api/v1/invoices/{id}/promotion", invCn02.getId())
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ANY"}"""))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invCn02.getId())
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ANY"}"""))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invCn02.getId())
                .with(sale.bearer(memberUser, UserRole.MEMBER))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ANY"}"""))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/invoices/{id}/promotion", invCn02.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ANY"}"""))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F14.4.1-17a, TC-F14.4.1-20a: số tiền giảm chốt lúc áp dù mã bị ngừng vẫn thu tiền được; áp mã cho hóa đơn chờ F7 MEMBER_PORTAL")
    void lockedDiscountAfterDeactivateAndMemberPortalInvoice() throws Exception {
        Long promoId = promo(null, "GIAM50K", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Long memberUser = sale.staff("hv.f7@example.com", UserRole.MEMBER, null);
        jdbc.update("UPDATE members SET user_id = ? WHERE id = ?", memberUser, memberId);
        Long pkgId = sale.pkg("TIMEF14", "TIME", null, 1_000_000, cn01, "ACTIVE");

        // AC-20: tạo hóa đơn chờ F7 rồi lễ tân áp mã GIAM50K
        PortalInvoiceDto portalInv = portalInvoiceService.createForMember(memberUser, memberId, cn01, pkgId);
        mvc.perform(post("/api/v1/invoices/{id}/promotion", portalInv.invoiceId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"GIAM50K"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.discount").value(50_000))
            .andExpect(jsonPath("$.total").value(950_000));

        // AC-17: mã bị ngừng sau khi áp -> F5 vẫn thu tiền 950.000 bình thường
        jdbc.update("UPDATE promotions SET status = 'INACTIVE' WHERE id = ?", promoId);
        mvc.perform(post("/api/v1/invoices/{id}/payments", portalInv.invoiceId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"method":"CASH"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.amount").value(950_000));
    }

    @Test
    @DisplayName("Áp mã lên hóa đơn subtotal = 0 (số tiền giảm bằng 0) → 422 và không tăng used_count")
    void applyPromotionToZeroSubtotalInvoiceReturns422() throws Exception {
        Long promoId = promo(cn01, "ZERO50K", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 10, 0, "ACTIVE");
        Invoice zeroInv = counterProductInvoice(cn01, 0);

        mvc.perform(post("/api/v1/invoices/{id}/promotion", zeroInv.getId())
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"code":"ZERO50K"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Hóa đơn không có số tiền để giảm."));

        assertThat(jdbc.queryForObject("SELECT used_count FROM promotions WHERE id = ?", Integer.class, promoId))
            .isZero();
    }
}
