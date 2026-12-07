package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItem;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceSource;
import vn.edu.hust.nhom6.gym.feature.trainer.repository.PtCommissionLookupRepository.CommissionInput;
import vn.edu.hust.nhom6.gym.feature.trainer.service.PtCommission;

/**
 * Kiểm chứng hoa hồng PT dùng đúng giá sau giảm {@code amount - discount_amount} sau khi N2 phân bổ giảm giá
 * (F14 T025, BR-F14-06, AC-F14.4.1-18, research R11 — không sửa mã F9).
 */
class PromotionPtCommissionTest {

    @Test
    @DisplayName("TC-F14.4.1-18a: hóa đơn PT 3.000.000 + sản phẩm 1.000.000 giảm 400.000 → dòng PT giảm 300.000, hoa hồng 10%/10 buổi = 27.000")
    void ptCommissionUsesNetPriceAfterAllocatedDiscount() {
        InvoiceItem ptLine = InvoiceItem.forPackage(10L, "Gói PT 10 buổi", 3_000_000);
        InvoiceItem productLine = InvoiceItem.forProduct(20L, "Whey Protein", 1_000_000, 1);
        ReflectionTestUtils.setField(ptLine, "id", 100L);
        ReflectionTestUtils.setField(productLine, "id", 101L);

        Invoice invoice = Invoice.pendingWithItems("HD000100", 1L, 5L, 2L, InvoiceSource.COUNTER,
            List.of(ptLine, productLine));
        invoice.applyDiscount(7L, 400_000);

        assertThat(ptLine.getDiscountAmount()).isEqualTo(300_000);
        assertThat(productLine.getDiscountAmount()).isEqualTo(100_000);

        int commission = PtCommission.calculate(
            new CommissionInput(new BigDecimal("0.10"), ptLine.getAmount(), ptLine.getDiscountAmount(), 10));
        assertThat(commission).isEqualTo(27_000);
    }
}
