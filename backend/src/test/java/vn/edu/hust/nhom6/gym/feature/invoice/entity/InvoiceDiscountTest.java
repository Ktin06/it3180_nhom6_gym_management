package vn.edu.hust.nhom6.gym.feature.invoice.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.InvoiceLineDraft;

/** N2 không có AC mới; kiểm trực tiếp bất biến tiền và hợp đồng nội bộ của issue #293. */
class InvoiceDiscountTest {
    @Test
    @DisplayName("N2: giảm theo tỷ lệ 300k/200k, gỡ rồi áp lại")
    void proportionalAndClear() {
        Invoice invoice = invoice(300_000, 200_000);
        invoice.applyDiscount(1L, 100_000);
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDiscountAmount).containsExactly(60_000, 40_000);
        assertThat(invoice.getTotal()).isEqualTo(400_000);
        assertThatThrownBy(() -> invoice.applyDiscount(2L, 1)).isInstanceOf(BusinessRuleException.class);
        invoice.clearDiscount();
        assertThat(invoice.getPromotionId()).isNull();
        assertThat(invoice.getDiscount()).isZero();
        assertThat(invoice.getTotal()).isEqualTo(500_000);
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDiscountAmount).containsOnly(0);
        invoice.applyDiscount(2L, 500_000);
        assertThat(invoice.getTotal()).isZero();
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDiscountAmount).containsExactly(300_000, 200_000);
    }

    @Test
    @DisplayName("N2: phần lẻ vào amount lớn nhất; hòa chọn ID nhỏ nhất, không phụ thuộc thứ tự list")
    void remainderUsesAmountThenId() {
        Invoice invoice = invoice(100_000, 100_000, 100_000);
        ReflectionTestUtils.setField(invoice.getItems().get(0), "id", 3L);
        ReflectionTestUtils.setField(invoice.getItems().get(2), "id", 1L);
        invoice.applyDiscount(null, 100_000);
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDiscountAmount)
            .containsExactly(33_333, 33_333, 33_334);
        Invoice unequal = invoice(2, 5, 3);
        unequal.applyDiscount(null, 3);
        assertThat(unequal.getItems()).extracting(InvoiceItem::getDiscountAmount).containsExactly(0, 3, 0);
    }

    @Test
    @DisplayName("N2: phần dư không vượt giá trị dòng, kể cả nhiều dòng một đồng")
    void tinyAmountsRemainBounded() {
        Invoice invoice = invoice(1, 1, 1, 1, 1, 1, 1, 1, 1, 1);
        invoice.applyDiscount(null, 9);
        assertThat(invoice.getItems()).extracting(InvoiceItem::getDiscountAmount)
            .containsExactly(1, 1, 1, 1, 1, 1, 1, 1, 1, 0);
        assertInvariant(invoice);
    }

    @Test
    @DisplayName("N2: bất biến tổng và giới hạn dòng trên dữ liệu ngẫu nhiên tái lập")
    void allocationInvariants() {
        Random random = new Random(293);
        for (int round = 0; round < 500; round++) {
            int[] amounts = random.ints(1 + random.nextInt(30), 0, 100_001).toArray();
            Invoice invoice = invoice(amounts);
            invoice.applyDiscount(null, random.nextInt(invoice.getSubtotal() + 1));
            assertInvariant(invoice);
        }
        Invoice large = invoice(Integer.MAX_VALUE - 1, 1);
        large.applyDiscount(null, Integer.MAX_VALUE - 1);
        assertInvariant(large);
    }

    @Test
    @DisplayName("N2: tổng bằng 0 không chia cho 0; tiền giảm sai không làm đổi entity")
    void zeroAndInvalidDiscounts() {
        Invoice invoice = invoice(0, 0);
        invoice.applyDiscount(1L, 0);
        assertInvariant(invoice);
        invoice.clearDiscount();
        for (int invalid : List.of(-1, 1)) {
            assertThatThrownBy(() -> invoice.applyDiscount(1L, invalid)).isInstanceOf(BusinessRuleException.class);
            assertThat(invoice.getPromotionId()).isNull();
            assertInvariant(invoice);
        }
        Invoice manual = invoice(10);
        manual.applyDiscount(null, 1);
        assertThatThrownBy(() -> manual.applyDiscount(1L, 1)).isInstanceOf(BusinessRuleException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PAID", "CANCELLED", "REFUNDED"})
    @DisplayName("N2: không áp/gỡ giảm trên hóa đơn đã kết thúc")
    void terminalStatesRejectDiscount(String status) {
        Invoice invoice = invoice(10);
        if (status.equals("CANCELLED")) {
            invoice.cancel();
        } else {
            invoice.markPaid(OffsetDateTime.now());
            if (status.equals("REFUNDED")) {
                invoice.markRefunded(1L, OffsetDateTime.now(), "Test");
            }
        }
        assertThatThrownBy(() -> invoice.applyDiscount(1L, 1)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(invoice::clearDiscount).isInstanceOf(BusinessRuleException.class);
        assertInvariant(invoice);
    }

    @Test
    @DisplayName("N2: kiểm quantity, tràn số và quyền sở hữu dòng trước khi đổi tổng")
    void validatesLinesAndProtectsAggregate() {
        assertThatThrownBy(() -> InvoiceLineDraft.product(1L, "Nước", 1, 0))
            .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> InvoiceItem.forProduct(1L, "Nước", Integer.MAX_VALUE, 2))
            .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> InvoiceItem.forTransferFee("Phí", -1)).isInstanceOf(BusinessRuleException.class);
        Invoice invoice = invoice(Integer.MAX_VALUE);
        InvoiceItem extra = InvoiceItem.forProduct(2L, "Khăn", 1, 1);
        assertThatThrownBy(() -> invoice.addItem(extra)).isInstanceOf(BusinessRuleException.class);
        assertThat(extra.getInvoice()).isNull();
        assertThat(invoice.getItems()).hasSize(1);
        Invoice other = invoice(0);
        assertThatThrownBy(() -> other.addItem(invoice.getItems().getFirst()))
            .isInstanceOf(BusinessRuleException.class);
        assertThat(other.getSubtotal()).isZero();
        assertThatThrownBy(() -> other.addItem(InvoiceItem.forPackage(1L, "Gói", 1)))
            .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> other.addItem(InvoiceItem.forTransferFee("Phí", 1)))
            .isInstanceOf(BusinessRuleException.class);
        assertThat(other.hasItemType(InvoiceItemType.PRODUCT)).isTrue();
    }

    @Test
    @DisplayName("N2: phí chuyển nhượng chặn giảm/mã trước khi đổi tổng và các dòng")
    void transferFeeDiscountIsRejectedInDomain() {
        for (boolean mixed : List.of(false, true)) {
            List<InvoiceItem> items = new ArrayList<>();
            items.add(InvoiceItem.forTransferFee("Phí", 100_000));
            if (mixed) items.add(InvoiceItem.forProduct(1L, "Nước", 10_000, 1));
            Invoice invoice = Invoice.pendingWithItems("HD000001", 1L, 1L, 1L, InvoiceSource.COUNTER, items);
            for (int variant = 0; variant < 3; variant++) {
                int discount = variant == 1 ? 0 : 1;
                Long promotionId = variant == 0 ? null : 1L;
                assertThatThrownBy(() -> invoice.applyDiscount(promotionId, discount))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessage("Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng.");
                assertThat(invoice.getPromotionId()).isNull();
                assertInvariant(invoice);
                assertThat(invoice.getDiscount()).isZero();
            }
            invoice.applyDiscount(null, 0);
            invoice.clearDiscount();
            assertInvariant(invoice);
        }
    }

    @Test
    @DisplayName("N2: dòng null có lỗi riêng; factory không nhận danh sách rỗng và getItems không sửa trực tiếp")
    void nullLineAndCollectionAreProtected() {
        Invoice invoice = invoice(1);
        assertThatThrownBy(() -> invoice.addItem(null)).isInstanceOf(BusinessRuleException.class)
            .hasMessage("Dòng hóa đơn không được để trống.");
        assertThatThrownBy(() -> Invoice.pendingWithItems("HD000001", 1L, null, 1L,
            InvoiceSource.COUNTER, List.of())).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> invoice.getItems().add(InvoiceItem.forProduct(2L, "Khăn", 1, 1)))
            .isInstanceOf(UnsupportedOperationException.class);
        assertInvariant(invoice);
    }

    private Invoice invoice(int... amounts) {
        List<InvoiceItem> items = new ArrayList<>();
        for (int i = 0; i < amounts.length; i++) {
            InvoiceItem item = InvoiceItem.forProduct((long) i + 1, "Sản phẩm", amounts[i], 1);
            ReflectionTestUtils.setField(item, "id", (long) i + 1);
            items.add(item);
        }
        return Invoice.pendingWithItems("HD000001", 1L, null, 1L, InvoiceSource.COUNTER, items);
    }

    private void assertInvariant(Invoice invoice) {
        assertThat(invoice.getItems().stream().mapToInt(InvoiceItem::getAmount).sum()).isEqualTo(invoice.getSubtotal());
        assertThat(invoice.getItems().stream().mapToInt(InvoiceItem::getDiscountAmount).sum())
            .isEqualTo(invoice.getDiscount());
        assertThat(invoice.getTotal()).isEqualTo(invoice.getSubtotal() - invoice.getDiscount()).isNotNegative();
        invoice.getItems().forEach(i -> assertThat(i.getDiscountAmount()).isBetween(0, i.getAmount()));
    }
}
