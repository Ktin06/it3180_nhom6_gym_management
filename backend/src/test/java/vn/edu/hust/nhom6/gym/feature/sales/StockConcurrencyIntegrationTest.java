package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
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
import org.springframework.transaction.support.TransactionTemplate;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockImportRequest;
import vn.edu.hust.nhom6.gym.feature.sales.service.InventoryService;
import vn.edu.hust.nhom6.gym.feature.sales.service.InventoryService.StockLine;

/**
 * Kiểm thử đồng thời kho hàng F12 (T037: TC-F12.2.1-07a và hai lần nhập đầu tiên cùng lúc).
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class StockConcurrencyIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 16, 0);

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branchId;
    private Long managerId;
    private Long receptionistId;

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

        branchId = taoHoacLayChiNhanh("CON_CN1", "Chi nhánh Đồng thời 1");
        managerId = taoTaiKhoan("ql.con@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistId = taoTaiKhoan("lt.con@gym.vn", UserRole.RECEPTIONIST);
        taoNhanVien(managerId, branchId, "Quản lý Đồng thời");
        taoNhanVien(receptionistId, branchId, "Lễ tân Đồng thời");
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
        jdbc.update("DELETE FROM branches WHERE code = 'CON_CN1'");
    }

    @Test
    @DisplayName("TC-F12.2.1-07a: Nhập 24 và trừ kho 3 cùng lúc: cả hai thành công, tồn cuối 31, có đủ 1 IN và 1 OUT")
    void tcF12_2_1_07a_concurrentImportAndDeduction() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000);
        chenTonKho(branchId, productId, 10);
        Long invoiceId = chenHoaDon(branchId, "HD000401", receptionistId);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Future<Void> importTask = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                inventoryService.importStock(
                        new CurrentUser(managerId, UserRole.BRANCH_MANAGER),
                        new StockImportRequest(null, productId, 24, 6000, "Nhập song song"));
                return null;
            });

            Future<Void> deductTask = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                transactionTemplate.executeWithoutResult(status -> inventoryService.deductForPaidInvoice(
                        invoiceId, branchId, List.of(new StockLine(productId, 3)), receptionistId));
                return null;
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            importTask.get(10, TimeUnit.SECONDS);
            deductTask.get(10, TimeUnit.SECONDS);

            Integer finalQty = jdbc.queryForObject(
                    "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                    Integer.class,
                    branchId,
                    productId);
            Integer inCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM stock_movements WHERE type = 'IN' AND quantity = 24", Integer.class);
            Integer outCount = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM stock_movements WHERE type = 'OUT' AND quantity = 3", Integer.class);

            assertThat(finalQty).isEqualTo(31);
            assertThat(inCount).isEqualTo(1);
            assertThat(outCount).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("R5: Hai lần nhập đầu tiên cùng lúc khi chưa có dòng tồn không đụng UNIQUE và cộng đủ tồn")
    void r5_concurrentFirstImportsDoNotFailUniqueConstraint() throws Exception {
        Long productId = chenSanPham("SP-MOI", "Sản phẩm mới", "cái", 20000);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        try {
            Future<Void> t1 = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                inventoryService.importStock(
                        new CurrentUser(managerId, UserRole.BRANCH_MANAGER),
                        new StockImportRequest(null, productId, 10, null, "Lô 1"));
                return null;
            });

            Future<Void> t2 = pool.submit(() -> {
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                inventoryService.importStock(
                        new CurrentUser(managerId, UserRole.BRANCH_MANAGER),
                        new StockImportRequest(null, productId, 15, null, "Lô 2"));
                return null;
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            t1.get(10, TimeUnit.SECONDS);
            t2.get(10, TimeUnit.SECONDS);

            Integer finalQty = jdbc.queryForObject(
                    "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                    Integer.class,
                    branchId,
                    productId);
            Integer moveCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class);
            assertThat(finalQty).isEqualTo(25);
            assertThat(moveCount).isEqualTo(2);
        } finally {
            pool.shutdownNow();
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

    private void taoNhanVien(Long userId, Long branchId, String fullName) {
        jdbc.update(
                "INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone) VALUES (?, ?, ?, ?, '0911111111')",
                userId,
                branchId,
                "NV-" + userId,
                fullName);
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
                        + "VALUES (?, ?, ?, 'COUNTER', 30000, 0, 30000, 'PENDING') RETURNING id",
                Long.class,
                branchId,
                code,
                createdBy);
    }
}
