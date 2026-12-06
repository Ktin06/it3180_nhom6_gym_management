package vn.edu.hust.nhom6.gym.feature.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.InvoiceLineDraft;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PayInvoiceRequest;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItem;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItemType;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceSource;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceStatus;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;

/** N2: persistence/rollback/version thật trên PostgreSQL Testcontainers; không thêm AC nghiệp vụ mới. */
@SpringBootTest(properties = "app.scheduling.enabled=false")
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class InvoiceMultipleItemsIntegrationTest {
    private static final String CONFLICT =
        "Dữ liệu hóa đơn vừa được cập nhật bởi thao tác khác. Vui lòng tải lại hóa đơn.";
    @Autowired InvoiceService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired PlatformTransactionManager transactionManager;
    SaleFixtures f;
    TransactionTemplate tx;
    Long actor;
    Long member;
    Long pkg;
    Long product;
    Long promotion;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 9, 0));
        f = new SaleFixtures(jdbc, tokens);
        f.reset();
        jdbc.update("DELETE FROM stock_movements");
        jdbc.update("DELETE FROM inventories");
        jdbc.update("DELETE FROM products");
        jdbc.update("DELETE FROM promotions");
        actor = f.staff("n2@example.com", UserRole.RECEPTIONIST, f.cn01);
        member = f.member("HV000293", "0912000293", f.cn01, "ACTIVE");
        pkg = f.pkg("N2_TIME", "TIME", null, 300_000, f.cn01, "ACTIVE");
        product = jdbc.queryForObject("""
            INSERT INTO products (sku, name, price) VALUES ('N2_WATER', 'Nước', 100000) RETURNING id
            """, Long.class);
        jdbc.update("""
            INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version)
            VALUES (?, ?, 10, 0, 0)
            ON CONFLICT (branch_id, product_id) DO UPDATE SET quantity = 10
            """, f.cn01, product);
        promotion = jdbc.queryForObject("""
            INSERT INTO promotions (code, type, value, start_at, end_at)
            VALUES ('N2', 'FIXED', 100000, '2026-01-01T00:00:00Z', '2027-01-01T00:00:00Z') RETURNING id
            """, Long.class);
        tx = new TransactionTemplate(transactionManager);
    }

    @Test
    @DisplayName("N2: nhiều loại dòng, giá snapshot, membership đúng dòng và giảm được lưu xuống DB")
    void mixedInvoiceAndSnapshot() {
        var created = service.createInvoice(actor, f.cn01, member, InvoiceSource.COUNTER,
            List.of(InvoiceLineDraft.packageLine(pkg), product(2)), 100_000, promotion);
        Invoice invoice = created.invoice();
        assertThat(invoice.getSubtotal()).isEqualTo(500_000);
        assertThat(invoice.getTotal()).isEqualTo(400_000);
        assertThat(created.memberships()).hasSize(1);
        Long packageItem = invoice.getItems().getFirst().getId();
        assertThat(jdbc.queryForObject("SELECT invoice_item_id FROM memberships WHERE id = ?", Long.class,
            created.memberships().getFirst().getId())).isEqualTo(packageItem);
        jdbc.update("UPDATE packages SET name = 'Tên mới', price = 1 WHERE id = ?", pkg);
        jdbc.update("UPDATE products SET name = 'Nước mới', price = 1 WHERE id = ?", product);
        tx.executeWithoutResult(s -> {
            Invoice loaded = load(invoice.getId());
            assertThat(loaded.hasItemType(InvoiceItemType.TRANSFER_FEE)).isFalse();
            assertThat(loaded.getItems()).extracting(InvoiceItem::getAmount).containsExactly(300_000, 200_000);
            assertThat(loaded.getItems().get(1).getDescription()).isEqualTo("Nước");
            assertThat(loaded.getItems().stream().mapToInt(InvoiceItem::getDiscountAmount).sum()).isEqualTo(100_000);
            assertThat(loaded.getPromotionId()).isEqualTo(promotion);
        });
    }

    @Test
    @DisplayName("N2: hỗn hợp ba loại dòng chỉ hợp lệ khi không có giảm giá hoặc mã")
    void mixedInvoiceWithTransferFeeWithoutDiscount() {
        var created = service.createInvoice(actor, f.cn01, member, InvoiceSource.COUNTER,
            List.of(InvoiceLineDraft.packageLine(pkg), product(2),
                InvoiceLineDraft.transferFee("Phí chuyển nhượng", 100_000)), null, null);
        assertThat(created.invoice().getSubtotal()).isEqualTo(600_000);
        assertThat(created.invoice().getTotal()).isEqualTo(600_000);
        assertThat(created.memberships()).hasSize(1);
        tx.executeWithoutResult(s -> {
            Invoice loaded = load(created.invoice().getId());
            assertThat(loaded.hasItemType(InvoiceItemType.TRANSFER_FEE)).isTrue();
            assertThat(loaded.getItems()).extracting(InvoiceItem::getDiscountAmount).containsOnly(0);
            loaded.applyDiscount(null, 0);
            loaded.clearDiscount();
        });
    }

    @Test
    @DisplayName("N2: phí chuyển nhượng từ chối giảm dương hoặc mã 0 đồng ở cả service và domain")
    void transferFeeRejectsDiscountWithoutMutation() {
        for (boolean mixed : List.of(false, true)) {
            for (int variant = 0; variant < 3; variant++) {
                int discount = variant == 1 ? 0 : 1;
                Long promotionId = variant == 0 ? null : promotion;
                List<InvoiceLineDraft> lines = mixed
                    ? List.of(InvoiceLineDraft.packageLine(pkg), product(1),
                        InvoiceLineDraft.transferFee("Phí", 100_000))
                    : List.of(InvoiceLineDraft.transferFee("Phí", 100_000));
                assertThatThrownBy(() -> service.createInvoice(actor, f.cn01, member,
                    InvoiceSource.COUNTER, lines, discount, promotionId))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessage("Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng.");
            }
        }
        assertThat(f.count("invoices")).isZero();
        assertThat(f.count("invoice_items")).isZero();
        assertThat(f.count("memberships")).isZero();
        assertThat(f.count("payments")).isZero();
        Invoice invoice = service.createCounterInvoice(actor, f.cn01, member,
            List.of(product(1), InvoiceLineDraft.transferFee("Phí", 100_000)));
        tx.executeWithoutResult(s -> {
            Invoice loaded = load(invoice.getId());
            for (int variant = 0; variant < 3; variant++) {
                int discount = variant == 1 ? 0 : 1;
                Long promotionId = variant == 0 ? null : promotion;
                assertThatThrownBy(() -> loaded.applyDiscount(promotionId, discount))
                    .isInstanceOf(BusinessRuleException.class);
            }
            service.saveDiscount(loaded);
        });
        assertThat(jdbc.queryForObject("SELECT discount FROM invoices WHERE id = ?", Integer.class, invoice.getId()))
            .isZero();
        assertThat(jdbc.queryForObject("SELECT promotion_id FROM invoices WHERE id = ?", Long.class, invoice.getId()))
            .isNull();
        assertThat(jdbc.queryForObject("SELECT total FROM invoices WHERE id = ?", Integer.class, invoice.getId()))
            .isEqualTo(invoice.getSubtotal());
        assertThat(jdbc.queryForList("SELECT discount_amount FROM invoice_items WHERE invoice_id = ?", Integer.class,
            invoice.getId())).containsOnly(0);
    }

    @Test
    @DisplayName("N2: khách lẻ toàn PRODUCT, chi tiết không đòi hồ sơ hội viên")
    void walkInCustomer() {
        Invoice invoice = service.createCounterInvoice(actor, f.cn01, null, List.of(product(2), product(1)));
        assertThat(invoice.getMemberId()).isNull();
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PENDING);
        assertThat(invoice.getSource()).isEqualTo(InvoiceSource.COUNTER);
        assertThat(invoice.getPromotionId()).isNull();
        assertThat(invoice.getDiscount()).isZero();
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDiscountAmount).containsOnly(0);
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDescription).containsOnly("Nước");
        assertThat(invoice.getItems()).extracting(InvoiceItem::getUnitPrice).containsOnly(100_000);
        assertThat(invoice.getItems()).extracting(InvoiceItem::getAmount).containsExactly(200_000, 100_000);
        assertThat(f.count("memberships")).isZero();
        assertThat(service.detail(me(), invoice.getId()).items()).hasSize(2);
        assertThat(invoice.getSubtotal()).isEqualTo(300_000);
        assertThat(invoice.getTotal()).isEqualTo(300_000);
    }

    @Test
    @DisplayName("N2: chặn thiếu member PACKAGE/TRANSFER_FEE, danh sách rỗng và số tiền sai trước ghi")
    void invalidInputsDoNotWrite() {
        for (InvoiceLineDraft line : List.of(InvoiceLineDraft.packageLine(pkg),
                InvoiceLineDraft.transferFee("Phí", 1))) {
            assertThatThrownBy(() -> service.createCounterInvoice(actor, f.cn01, null, List.of(product(1), line)))
                .isInstanceOf(BusinessRuleException.class);
        }
        assertThatThrownBy(() -> service.createCounterInvoice(actor, f.cn01, null, List.of()))
            .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.createInvoice(actor, f.cn01, null, InvoiceSource.COUNTER,
            List.of(product(1)), 100_001, null)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.createCounterInvoice(actor, f.cn01, null,
            List.of(InvoiceLineDraft.product(product, "Nước", Integer.MAX_VALUE, 2))))
            .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.createCounterInvoice(actor, f.cn01, null,
            List.of(InvoiceLineDraft.product(product, "Nước", Integer.MAX_VALUE, 1), product(1))))
            .isInstanceOf(BusinessRuleException.class);
        assertThat(f.count("invoices")).isZero();
        assertThat(f.count("invoice_items")).isZero();
    }

    @Test
    @DisplayName("N2: hai dòng gói cùng loại bị chặn và rollback cả hóa đơn/membership đã tạo")
    void membershipFailureRollsBackAllRows() {
        assertThatThrownBy(() -> service.createCounterInvoice(actor, f.cn01, member,
            List.of(InvoiceLineDraft.packageLine(pkg), product(1), InvoiceLineDraft.packageLine(pkg))))
            .isInstanceOf(BusinessRuleException.class);
        assertThat(f.count("invoices")).isZero();
        assertThat(f.count("invoice_items")).isZero();
        assertThat(f.count("memberships")).isZero();
    }

    @Test
    @DisplayName("N2: áp/gỡ mã đã tạo, giảm toàn bộ, phần lẻ và hóa đơn 0 đồng được persist đúng")
    void discountsPersistAndReset() {
        Invoice invoice = service.createCounterInvoice(actor, f.cn01, null, List.of(product(1), product(1), product(1)));
        tx.executeWithoutResult(s -> {
            Invoice loaded = load(invoice.getId());
            loaded.applyDiscount(promotion, 100_000);
            service.saveDiscount(loaded);
        });
        assertThat(jdbc.queryForList("SELECT discount_amount FROM invoice_items WHERE invoice_id = ? ORDER BY id",
            Integer.class, invoice.getId())).containsExactly(33_334, 33_333, 33_333);
        tx.executeWithoutResult(s -> {
            Invoice loaded = load(invoice.getId());
            loaded.clearDiscount();
            service.saveDiscount(loaded);
        });
        assertThat(jdbc.queryForObject("SELECT discount FROM invoices WHERE id = ?", Integer.class, invoice.getId()))
            .isZero();
        tx.executeWithoutResult(s -> {
            Invoice loaded = load(invoice.getId());
            loaded.applyDiscount(promotion, loaded.getSubtotal());
            service.saveDiscount(loaded);
        });
        assertThat(jdbc.queryForObject("SELECT total FROM invoices WHERE id = ?", Integer.class, invoice.getId()))
            .isZero();
        Invoice zero = service.createInvoice(actor, f.cn01, null, InvoiceSource.COUNTER,
            List.of(InvoiceLineDraft.product(product, "Tặng", 0, 1)), 0, promotion).invoice();
        assertThat(zero.getTotal()).isZero();
        assertThat(zero.getPromotionId()).isEqualTo(promotion);
    }

    @ParameterizedTest
    @ValueSource(strings = {"APPLY", "CLEAR", "PAY", "CANCEL"})
    @DisplayName("N2: transaction đã đọc cũ bị 409 khi đua áp/gỡ/thu/hủy; không ghi đè tiền")
    void staleDiscountCannotOverwriteConcurrentUpdate(String operation) throws Exception {
        Invoice invoice = service.createCounterInvoice(actor, f.cn01, null, List.of(product(1)));
        if (operation.equals("CLEAR")) {
            tx.executeWithoutResult(s -> {
                Invoice loaded = load(invoice.getId());
                loaded.applyDiscount(promotion, 10);
                service.saveDiscount(loaded);
            });
        }
        CyclicBarrier bothRead = new CyclicBarrier(2);
        var winnerCommitted = new java.util.concurrent.CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var loser = pool.submit(() -> {
                try {
                    tx.executeWithoutResult(s -> {
                        Invoice loaded = load(invoice.getId());
                        loaded.getItems().size();
                        await(bothRead);
                        try {
                            if (!winnerCommitted.await(15, TimeUnit.SECONDS)) {
                                throw new AssertionError("Winner did not commit");
                            }
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                            throw new AssertionError(ex);
                        }
                        if (operation.equals("CLEAR")) loaded.clearDiscount();
                        else loaded.applyDiscount(promotion, 99);
                        service.saveDiscount(loaded);
                    });
                    return "NO_CONFLICT";
                } catch (ConflictException ex) {
                    return ex.getMessage();
                }
            });
            var winner = pool.submit(() -> {
                try {
                    tx.executeWithoutResult(s -> {
                        Invoice loaded = load(invoice.getId());
                        loaded.getItems().size();
                        await(bothRead);
                        switch (operation) {
                            case "PAY" -> service.pay(me(), invoice.getId(), new PayInvoiceRequest(
                                vn.edu.hust.nhom6.gym.feature.invoice.entity.PaymentMethod.CASH, null));
                            case "CANCEL" -> service.cancel(me(), invoice.getId());
                            case "CLEAR" -> { loaded.clearDiscount(); service.saveDiscount(loaded); }
                            default -> { loaded.applyDiscount(promotion, 0); service.saveDiscount(loaded); }
                        }
                    });
                } finally {
                    winnerCommitted.countDown();
                }
            });
            winner.get(20, TimeUnit.SECONDS);
            assertThat(loser.get(20, TimeUnit.SECONDS)).isEqualTo(CONFLICT);
        }
        assertThat(jdbc.queryForObject("SELECT discount FROM invoices WHERE id = ?", Integer.class, invoice.getId()))
            .isZero();
        assertThat(jdbc.queryForObject("SELECT sum(discount_amount) FROM invoice_items WHERE invoice_id = ?",
            Integer.class, invoice.getId())).isZero();
    }

    private void await(CyclicBarrier barrier) {
        try { barrier.await(10, TimeUnit.SECONDS); }
        catch (Exception ex) { throw new AssertionError(ex); }
    }

    private InvoiceLineDraft product(int quantity) {
        // Mô phỏng service F12: giá/tên được đọc ở server, không lấy từ HTTP request.
        return jdbc.queryForObject("SELECT id, name, price FROM products WHERE id = ?",
            (rs, row) -> InvoiceLineDraft.product(rs.getLong("id"), rs.getString("name"), rs.getInt("price"), quantity),
            product);
    }

    private CurrentUser me() {
        return new CurrentUser(actor, UserRole.RECEPTIONIST);
    }

    private Invoice load(Long id) {
        return service.getInScope(id, me());
    }
}
