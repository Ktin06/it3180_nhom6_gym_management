package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử đầu cuối thu tiền hóa đơn bán hàng qua F5, áp mã F14, đổi giá và hoàn tiền
 * (T049–T050: TC-F12.6.1-01b đến 07a, TC-F12.1.1-05a, TC-F12.5.1-09a, TC-F12.3.1-07a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PosPaymentIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 6, 14, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MutableClock clock;

    private Long branch1Id;
    private Long ownerId;
    private Long manager1Id;
    private Long receptionist1Id;
    private Long receptionist2Id;

    @BeforeEach
    void chuanBiDuLieu() {
        clock.setVn(NOW_VN);
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "payments",
                "memberships",
                "invoice_items",
                "invoices",
                "promotions",
                "packages",
                "audit_logs",
                "staff",
                "members",
                "users");

        branch1Id = taoHoacLayChiNhanh("POSP_CN1", "Chi nhánh POS Payment 1");

        ownerId = taoTaiKhoan("owner.posp@gym.vn", UserRole.SUPER_ADMIN);
        manager1Id = taoTaiKhoan("ql1.posp@gym.vn", UserRole.BRANCH_MANAGER);
        receptionist1Id = taoTaiKhoan("lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        receptionist2Id = taoTaiKhoan("lt2.posp@gym.vn", UserRole.RECEPTIONIST);

        taoNhanVien(manager1Id, branch1Id, "Nguyễn Văn Quản");
        taoNhanVien(receptionist1Id, branch1Id, "Lê Thị Tân 1");
        taoNhanVien(receptionist2Id, branch1Id, "Lê Thị Tân 2");
    }

    @AfterEach
    void donDuLieu() {
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "payments",
                "memberships",
                "invoice_items",
                "invoices",
                "promotions",
                "packages",
                "audit_logs",
                "staff",
                "members",
                "users");
        jdbc.update("DELETE FROM branches WHERE code = 'POSP_CN1'");
    }

    @Test
    @DisplayName("TC-F12.6.1-01b: Thu tiền mặt hóa đơn bán hàng qua F5 trừ kho đúng và ghi 2 dòng OUT")
    void tcF12_6_1_01b_payPosInvoiceDeductsStockAndRecordsOutMovements() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);
        chenTonKho(branch1Id, gangId, 5, 2);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        Long invoiceId = lapHoaDonPos(ltToken, List.of(
                Map.of("productId", nuocId, "quantity", 2),
                Map.of("productId", gangId, "quantity", 1)));

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(18);
        assertThat(layTonKho(branch1Id, gangId)).isEqualTo(4);

        List<Map<String, Object>> movements = jdbc.queryForList(
                "SELECT product_id, type, quantity, invoice_id, created_by "
                        + "FROM stock_movements WHERE invoice_id = ? ORDER BY product_id ASC",
                invoiceId);
        assertThat(movements).hasSize(2);
        assertThat(movements.get(0).get("product_id")).isEqualTo(nuocId);
        assertThat(movements.get(0).get("type")).isEqualTo("OUT");
        assertThat(movements.get(0).get("quantity")).isEqualTo(2);
        assertThat(movements.get(0).get("created_by")).isEqualTo(receptionist1Id);
        assertThat(movements.get(1).get("product_id")).isEqualTo(gangId);
        assertThat(movements.get(1).get("type")).isEqualTo("OUT");
        assertThat(movements.get(1).get("quantity")).isEqualTo(1);
        assertThat(movements.get(1).get("created_by")).isEqualTo(receptionist1Id);
    }

    @Test
    @DisplayName("TC-F12.6.1-02a: Hóa đơn chờ bán hàng lập hôm trước thu tiền qua F5 vẫn trừ kho đúng")
    void tcF12_6_1_02a_payPreviousDayPendingPosInvoiceViaF5DeductsStock() throws Exception {
        clock.setVn(NOW_VN.minusDays(1));
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        Long invoiceId = lapHoaDonPos(ltToken, List.of(Map.of("productId", nuocId, "quantity", 3)));

        // Sang ngày hôm sau, thu tiền trên F5
        clock.setVn(NOW_VN);
        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"BANK_TRANSFER\",\"transactionRef\":\"FT12345\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(17);
        Integer outCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE invoice_id = ? AND type = 'OUT' AND quantity = 3",
                Integer.class,
                invoiceId);
        assertThat(outCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F12.6.1-03a: Thiếu hàng lúc thu tiền trả 422 đúng câu lỗi, hóa đơn B giữ PENDING, không có phiếu thu/OUT")
    void tcF12_6_1_03a_insufficientStockAtPaymentReturns422AndKeepsPending() throws Exception {
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        chenTonKho(branch1Id, gangId, 5, 2);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        Long invoiceA = lapHoaDonPos(ltToken, List.of(Map.of("productId", gangId, "quantity", 5)));
        Long invoiceB = lapHoaDonPos(ltToken, List.of(Map.of("productId", gangId, "quantity", 5)));

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceA)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        assertThat(layTonKho(branch1Id, gangId)).isZero();

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceB)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail")
                        .value("Không đủ hàng: Găng tay chỉ còn 0 đôi. Hủy hóa đơn này và lập hóa đơn mới."));

        String statusB = jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceB);
        assertThat(statusB).isEqualTo("PENDING");
        Integer paymentB = jdbc.queryForObject(
                "SELECT COUNT(*) FROM payments WHERE invoice_id = ?", Integer.class, invoiceB);
        assertThat(paymentB).isZero();
        Integer movementB = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE invoice_id = ?", Integer.class, invoiceB);
        assertThat(movementB).isZero();
    }

    @Test
    @DisplayName("TC-F12.6.1-04b: Một dòng thiếu hàng thì rollback toàn bộ, không trừ dòng nào")
    void tcF12_6_1_04b_partialShortageRollsBackAllStockDeductions() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);
        chenTonKho(branch1Id, gangId, 5, 2);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        Long invoiceId = lapHoaDonPos(ltToken, List.of(
                Map.of("productId", nuocId, "quantity", 2),
                Map.of("productId", gangId, "quantity", 3)));

        // Quản lý điều chỉnh giảm găng tay từ 5 xuống 2 trước khi lễ tân thu tiền
        String qlToken = bearer(manager1Id, "ql1.posp@gym.vn", UserRole.BRANCH_MANAGER);
        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, qlToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", gangId,
                                "change", -3,
                                "note", "Hỏng 3 đôi"))))
                .andExpect(status().isCreated());
        assertThat(layTonKho(branch1Id, gangId)).isEqualTo(2);

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail")
                        .value("Không đủ hàng: Găng tay chỉ còn 2 đôi. Hủy hóa đơn này và lập hóa đơn mới."));

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(20);
        assertThat(layTonKho(branch1Id, gangId)).isEqualTo(2);
        String invStatus = jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invoiceId);
        assertThat(invStatus).isEqualTo("PENDING");
        Integer outCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE invoice_id = ?", Integer.class, invoiceId);
        assertThat(outCount).isZero();
    }

    @Test
    @DisplayName("TC-F12.6.1-05b: Hai quầy thu tiền cùng lúc món cuối: một 200, một 422, tồn 0 và đúng 1 dòng OUT")
    void tcF12_6_1_05b_concurrentPaymentForLastItemAllowsOnlyOne() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 1, 0);

        String lt1Token = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        String lt2Token = bearer(receptionist2Id, "lt2.posp@gym.vn", UserRole.RECEPTIONIST);

        Long invoice1 = lapHoaDonPos(lt1Token, List.of(Map.of("productId", nuocId, "quantity", 1)));
        Long invoice2 = lapHoaDonPos(lt2Token, List.of(Map.of("productId", nuocId, "quantity", 1)));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> f1 = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return mvc.perform(post("/api/v1/invoices/{id}/payments", invoice1)
                                .header(HttpHeaders.AUTHORIZATION, lt1Token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"method\":\"CASH\"}"))
                        .andReturn().getResponse().getStatus();
            });
            Future<Integer> f2 = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return mvc.perform(post("/api/v1/invoices/{id}/payments", invoice2)
                                .header(HttpHeaders.AUTHORIZATION, lt2Token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"method\":\"CASH\"}"))
                        .andReturn().getResponse().getStatus();
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            int s1 = f1.get(15, TimeUnit.SECONDS);
            int s2 = f2.get(15, TimeUnit.SECONDS);
            assertThat(List.of(s1, s2)).containsExactlyInAnyOrder(200, 422);
        } finally {
            pool.shutdownNow();
        }

        assertThat(layTonKho(branch1Id, nuocId)).isZero();
        Integer outCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE product_id = ? AND type = 'OUT'",
                Integer.class,
                nuocId);
        assertThat(outCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F12.6.1-06a: Hóa đơn bán hàng áp mã còn 0 đồng vẫn thu tiền thành công và trừ kho")
    void tcF12_6_1_06a_zeroTotalPosInvoiceStillDeductsStock() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 10, 0);
        chenMaGiamGia(branch1Id, "FREE10K", "FIXED", 10_000, null, 0);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        Long invoiceId = lapHoaDonPos(ltToken, List.of(Map.of("productId", nuocId, "quantity", 1)));

        mvc.perform(post("/api/v1/invoices/{id}/promotion", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"FREE10K\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.amount").value(0));

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(9);
        Integer outCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE invoice_id = ? AND type = 'OUT' AND quantity = 1",
                Integer.class,
                invoiceId);
        assertThat(outCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F12.6.1-07a: Thu tiền hóa đơn bán gói (PACKAGE) không đụng tới kho và không tạo stock_movements")
    void tcF12_6_1_07a_packageInvoicePaymentDoesNotTouchStock() throws Exception {
        Long memberId = chenHoiVien(branch1Id, "HV000001", "Nguyễn Văn Hội");
        Long packageId = chenGoiTap(branch1Id, "GOI-1M", "Gói 1 tháng", 500_000);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        MvcResult createRes = mvc.perform(post("/api/v1/invoices")
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "memberId", memberId,
                                "items", List.of(Map.of(
                                        "itemType", "PACKAGE",
                                        "packageId", packageId))))))
                .andExpect(status().isCreated())
                .andReturn();
        Long invoiceId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .get("invoiceId").asLong();

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        Integer movementCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class);
        assertThat(movementCount).isZero();
    }

    @Test
    @DisplayName("TC-F12.1.1-05a: Đổi giá sản phẩm không làm đổi hóa đơn chờ đã lập; hóa đơn sau dùng giá mới")
    void tcF12_1_1_05a_priceChangeDoesNotAffectExistingPendingInvoice() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 0);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        String ccToken = bearer(ownerId, "owner.posp@gym.vn", UserRole.SUPER_ADMIN);

        Long oldInvoiceId = lapHoaDonPos(ltToken, List.of(Map.of("productId", nuocId, "quantity", 2)));

        // Chủ chuỗi đổi giá từ 10.000 lên 12.000
        mvc.perform(put("/api/v1/products/{id}", nuocId)
                        .header(HttpHeaders.AUTHORIZATION, ccToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Nước suối 500ml\",\"unit\":\"chai\",\"price\":12000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(12_000));

        // Thu tiền hóa đơn cũ vẫn giữ giá 10.000, tổng 20.000
        mvc.perform(post("/api/v1/invoices/{id}/payments", oldInvoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(20_000));

        Map<String, Object> oldItem = jdbc.queryForMap(
                "SELECT unit_price, amount FROM invoice_items WHERE invoice_id = ?", oldInvoiceId);
        assertThat(oldItem.get("unit_price")).isEqualTo(10_000);
        assertThat(oldItem.get("amount")).isEqualTo(20_000);

        // Hóa đơn lập sau dùng giá mới 12.000
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", nuocId, "quantity", 2))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].unitPrice").value(12_000))
                .andExpect(jsonPath("$.total").value(24_000));
    }

    @Test
    @DisplayName("TC-F12.5.1-09a: Áp mã giảm giá F14 lên hóa đơn bán hàng chia discount_amount xuống từng dòng, tồn không đổi")
    void tcF12_5_1_09a_applyPromotionToPosInvoiceDistributesDiscountAndKeepsStock() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);
        chenTonKho(branch1Id, gangId, 5, 2);
        chenMaGiamGia(branch1Id, "GIAM50K", "FIXED", 50_000, null, 100_000);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        Long invoiceId = lapHoaDonPos(ltToken, List.of(
                Map.of("productId", nuocId, "quantity", 2),
                Map.of("productId", gangId, "quantity", 1)));

        mvc.perform(post("/api/v1/invoices/{id}/promotion", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"GIAM50K\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.discount").value(50_000))
                .andExpect(jsonPath("$.total").value(120_000));

        List<Integer> lineDiscounts = jdbc.queryForList(
                "SELECT discount_amount FROM invoice_items WHERE invoice_id = ? ORDER BY id ASC",
                Integer.class,
                invoiceId);
        assertThat(lineDiscounts).hasSize(2);
        assertThat(lineDiscounts.stream().mapToInt(Integer::intValue).sum()).isEqualTo(50_000);
        assertThat(lineDiscounts.get(0)).isPositive();
        assertThat(lineDiscounts.get(1)).isPositive();

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(20);
        assertThat(layTonKho(branch1Id, gangId)).isEqualTo(5);
    }

    @Test
    @DisplayName("TC-F12.3.1-07a: Hoàn tiền hóa đơn bán hàng đã PAID ở F5 không tự cộng kho và không tạo stock_movements mới")
    void tcF12_3_1_07a_refundPaidPosInvoiceDoesNotRestoreStock() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);

        String ltToken = bearer(receptionist1Id, "lt1.posp@gym.vn", UserRole.RECEPTIONIST);
        String qlToken = bearer(manager1Id, "ql1.posp@gym.vn", UserRole.BRANCH_MANAGER);

        Long invoiceId = lapHoaDonPos(ltToken, List.of(Map.of("productId", nuocId, "quantity", 2)));

        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, ltToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CASH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(18);

        mvc.perform(post("/api/v1/invoices/{id}/refund", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, qlToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refundReason\":\"Khách đổi ý trả lại tiền\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REFUNDED"));

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(18);
        Integer movementCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE invoice_id = ?", Integer.class, invoiceId);
        assertThat(movementCount).isEqualTo(1); // chỉ có 1 dòng OUT lúc thu tiền, không có dòng mới khi hoàn tiền
    }

    private Long lapHoaDonPos(String token, List<Map<String, Object>> items) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("items", items))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("invoiceId").asLong();
    }

    private Long taoHoacLayChiNhanh(String code, String name) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM branches WHERE code = ?", Long.class, code);
        if (!ids.isEmpty()) {
            return ids.getFirst();
        }
        return jdbc.queryForObject(
                "INSERT INTO branches (code, name, address, phone, open_time, close_time, status) "
                        + "VALUES (?, ?, 'Hà Nội', '0900000000', '06:00', '22:00', 'ACTIVE') RETURNING id",
                Long.class,
                code,
                name);
    }

    private Long taoTaiKhoan(String email, UserRole role) {
        return jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role, status) VALUES (?, 'hash', ?, 'ACTIVE') RETURNING id",
                Long.class,
                email,
                role.name());
    }

    private void taoNhanVien(Long userId, Long branchId, String fullName) {
        jdbc.update(
                "INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone) VALUES (?, ?, ?, ?, '0911111111')",
                userId,
                branchId,
                "NV-" + userId,
                fullName);
    }

    private Long chenHoiVien(Long branchId, String memberCode, String fullName) {
        return jdbc.queryForObject(
                "INSERT INTO members (home_branch_id, member_code, full_name, phone, status) "
                        + "VALUES (?, ?, ?, '0988888888', 'ACTIVE') RETURNING id",
                Long.class,
                branchId,
                memberCode,
                fullName);
    }

    private Long chenGoiTap(Long branchId, String code, String name, int price) {
        return jdbc.queryForObject(
                "INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status) "
                        + "VALUES (?, ?, ?, 'TIME', 30, NULL, ?, 'ACTIVE') RETURNING id",
                Long.class,
                branchId,
                code,
                name,
                price);
    }

    private Long chenSanPham(String sku, String name, String unit, int price, String status) {
        return jdbc.queryForObject(
                "INSERT INTO products (sku, name, unit, price, status) VALUES (?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                sku,
                name,
                unit,
                price,
                status);
    }

    private void chenTonKho(Long branchId, Long productId, int quantity, int minQuantity) {
        jdbc.update(
                "INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) VALUES (?, ?, ?, ?, 0)",
                branchId,
                productId,
                quantity,
                minQuantity);
    }

    private void chenMaGiamGia(
            Long branchId, String code, String type, int value, Integer maxDiscount, int minAmount) {
        OffsetDateTime startAt = OffsetDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.UTC);
        OffsetDateTime endAt = OffsetDateTime.of(2026, 12, 31, 23, 59, 0, 0, ZoneOffset.UTC);
        jdbc.update(
                "INSERT INTO promotions (branch_id, code, type, value, max_discount, min_amount, start_at, end_at, usage_limit, used_count, status, version) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 100, 0, 'ACTIVE', 0)",
                branchId,
                code,
                type,
                value,
                maxDiscount,
                minAmount,
                startAt,
                endAt);
    }

    private int layTonKho(Long branchId, Long productId) {
        Integer qty = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                productId);
        return qty == null ? 0 : qty;
    }

    private String bearer(Long userId, String email, UserRole role) {
        return "Bearer " + JwtTestSupport.accessToken(userId, email, role);
    }
}
