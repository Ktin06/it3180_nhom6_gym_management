package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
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
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.sales.service.InventoryService;
import vn.edu.hust.nhom6.gym.feature.sales.service.InventoryService.StockLine;

/**
 * Kiểm thử hàm trừ kho nội bộ {@code deductForPaidInvoice} (T035: TC-F12.6.1-01a, 04a, 05a).
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class StockDeductionTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 15, 0);

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branchId;
    private Long userId;

    @BeforeEach
    void chuanBiDuLieu() {
        clock.setVn(NOW_VN);
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "invoice_items",
                "invoices",
                "audit_logs",
                "staff",
                "members",
                "users");

        branchId = taoHoacLayChiNhanh("DED_CN1", "Chi nhánh Trừ kho 1");
        userId = taoTaiKhoan("lt.ded@gym.vn", UserRole.RECEPTIONIST);
    }

    @AfterEach
    void donDuLieu() {
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "invoice_items",
                "invoices",
                "audit_logs",
                "staff",
                "members",
                "users");
        jdbc.update("DELETE FROM branches WHERE code = 'DED_CN1'");
    }

    @Test
    @DisplayName("TC-F12.6.1-01a: Trừ đúng tồn kho và ghi dòng OUT có invoice_id, created_by; ngoài giao dịch lỗi MANDATORY")
    void tcF12_6_1_01a_deductCorrectlyAndRequiresTransaction() {
        Long p1 = chenSanPham("NUOC", "Nước suối", "chai", 10000);
        Long p2 = chenSanPham("GANG", "Găng tay", "đôi", 150000);
        chenTonKho(branchId, p1, 20);
        chenTonKho(branchId, p2, 5);
        Long invoiceId = chenHoaDon(branchId, "HD000201", userId);

        assertThatThrownBy(() -> inventoryService.deductForPaidInvoice(
                        invoiceId, branchId, List.of(new StockLine(p1, 1)), userId))
                .isInstanceOf(IllegalTransactionStateException.class);

        transactionTemplate.executeWithoutResult(status -> inventoryService.deductForPaidInvoice(
                invoiceId, branchId, List.of(new StockLine(p1, 2), new StockLine(p2, 1)), userId));

        Integer qty1 = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                p1);
        Integer qty2 = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                p2);
        assertThat(qty1).isEqualTo(18);
        assertThat(qty2).isEqualTo(4);

        List<Map<String, Object>> movements = jdbc.queryForList(
                "SELECT product_id, type, quantity, invoice_id, created_by FROM stock_movements ORDER BY product_id ASC");
        assertThat(movements).hasSize(2);
        assertThat(movements.get(0).get("type")).isEqualTo("OUT");
        assertThat(movements.get(0).get("quantity")).isEqualTo(2);
        assertThat(movements.get(0).get("invoice_id")).isEqualTo(invoiceId);
        assertThat(movements.get(0).get("created_by")).isEqualTo(userId);
    }

    @Test
    @DisplayName("TC-F12.6.1-04a: Một dòng thiếu hàng ném BusinessRuleException và rollback toàn bộ không trừ dòng nào")
    void tcF12_6_1_04a_insufficientLineRollsBackAll() {
        Long p1 = chenSanPham("NUOC", "Nước suối", "chai", 10000);
        Long p2 = chenSanPham("GANG", "Găng tay", "đôi", 150000);
        chenTonKho(branchId, p1, 10);
        chenTonKho(branchId, p2, 1);
        Long invoiceId = chenHoaDon(branchId, "HD000202", userId);

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                        inventoryService.deductForPaidInvoice(
                                invoiceId, branchId, List.of(new StockLine(p1, 3), new StockLine(p2, 2)), userId)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Không đủ hàng: Găng tay chỉ còn 1 đôi. Hủy hóa đơn này và lập hóa đơn mới.");

        Integer qty1 = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                p1);
        Integer qty2 = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                p2);
        Integer outCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class);
        assertThat(qty1).isEqualTo(10);
        assertThat(qty2).isEqualTo(1);
        assertThat(outCount).isZero();
    }

    @Test
    @DisplayName("TC-F12.6.1-05a: Hai luồng tranh món cuối: một thành công, một ném BusinessRuleException, tồn cuối bằng 0")
    void tcF12_6_1_05a_concurrentLastItemRace() throws Exception {
        Long p1 = chenSanPham("GANG-CUOI", "Găng cuối", "đôi", 150000);
        chenTonKho(branchId, p1, 1);
        Long inv1 = chenHoaDon(branchId, "HD000301", userId);
        Long inv2 = chenHoaDon(branchId, "HD000302", userId);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Future<String> f1 = pool.submit(() -> runDeduct(inv1, p1, 1, ready, start));
            Future<String> f2 = pool.submit(() -> runDeduct(inv2, p1, 1, ready, start));

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<String> results = List.of(f1.get(10, TimeUnit.SECONDS), f2.get(10, TimeUnit.SECONDS));
            assertThat(results).containsExactlyInAnyOrder("OK", "FAIL_422");

            Integer finalQty = jdbc.queryForObject(
                    "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                    Integer.class,
                    branchId,
                    p1);
            Integer outCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements WHERE type = 'OUT'", Integer.class);
            assertThat(finalQty).isZero();
            assertThat(outCount).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    private String runDeduct(
            Long invoiceId, Long productId, int qty, CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            start.await(5, TimeUnit.SECONDS);
            transactionTemplate.executeWithoutResult(status -> inventoryService.deductForPaidInvoice(
                    invoiceId, branchId, List.of(new StockLine(productId, qty)), userId));
            return "OK";
        } catch (BusinessRuleException ex) {
            return "FAIL_422";
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private Long taoHoacLayChiNhanh(String code, String name) {
        List<Long> existing = jdbc.queryForList("SELECT id FROM branches WHERE code = ?", Long.class, code);
        if (!existing.isEmpty()) {
            return existing.get(0);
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

    private Long chenSanPham(String sku, String name, String unit, int price) {
        return jdbc.queryForObject(
                "INSERT INTO products (sku, name, unit, price, status) VALUES (?, ?, ?, ?, 'ACTIVE') RETURNING id",
                Long.class,
                sku,
                name,
                unit,
                price);
    }

    private void chenTonKho(Long branchId, Long productId, int quantity) {
        jdbc.update(
                "INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) VALUES (?, ?, ?, 0, 0)",
                branchId,
                productId,
                quantity);
    }

    private Long chenHoaDon(Long branchId, String code, Long createdBy) {
        return jdbc.queryForObject(
                "INSERT INTO invoices (branch_id, code, created_by, source, subtotal, discount, total, status) "
                        + "VALUES (?, ?, ?, 'COUNTER', 10000, 0, 10000, 'PENDING') RETURNING id",
                Long.class,
                branchId,
                code,
                createdBy);
    }
}
