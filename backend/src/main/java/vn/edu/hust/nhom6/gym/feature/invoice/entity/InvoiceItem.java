package vn.edu.hust.nhom6.gym.feature.invoice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/** Dòng hóa đơn (bảng {@code invoice_items}). Giá chép tại thời điểm bán, không đổi khi gói sửa giá (BR-F3-13). */
@Entity
@Table(name = "invoice_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InvoiceItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false, length = 20)
    private InvoiceItemType itemType;

    @Column(name = "package_id")
    private Long packageId;

    /** F12 (v3). */
    @Column(name = "product_id")
    private Long productId;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false)
    private Integer unitPrice;

    /** {@code quantity * unit_price} (CHECK {@code ck_invoice_items_amount}). */
    @Column(nullable = false)
    private Integer amount;

    @Column(name = "discount_amount", nullable = false)
    private Integer discountAmount;

    /** Dòng bán một gói tập: số lượng 1, giá và tên chép từ {@code packages} (S7, BR-F3-13). */
    public static InvoiceItem forPackage(Long packageId, String packageName, int price) {
        InvoiceItem item = priced(InvoiceItemType.PACKAGE, packageName, price, 1);
        if (packageId == null || packageId <= 0) {
            throw new BusinessRuleException("Mã gói hóa đơn không hợp lệ.");
        }
        item.packageId = packageId;
        return item;
    }

    /** Giá/tên phải là snapshot do service F12 đọc từ products, không lấy từ request. */
    public static InvoiceItem forProduct(Long productId, String name, int price, int quantity) {
        if (productId == null || productId <= 0) {
            throw new BusinessRuleException("Mã sản phẩm hóa đơn không hợp lệ.");
        }
        InvoiceItem item = priced(InvoiceItemType.PRODUCT, name, price, quantity);
        item.productId = productId;
        return item;
    }

    /** Phí do service F15 tính từ system_configs ở server; luôn một dòng, số lượng 1. */
    public static InvoiceItem forTransferFee(String description, int fee) {
        return priced(InvoiceItemType.TRANSFER_FEE, description, fee, 1);
    }

    private static InvoiceItem priced(InvoiceItemType type, String description, int price, int quantity) {
        if (description == null || description.isBlank() || description.length() > 255
                || price < 0 || quantity <= 0 || (long) price * quantity > Integer.MAX_VALUE) {
            throw new BusinessRuleException("Mô tả, số lượng hoặc số tiền dòng hóa đơn không hợp lệ.");
        }
        InvoiceItem item = new InvoiceItem();
        item.itemType = type;
        item.description = description;
        item.quantity = quantity;
        item.unitPrice = price;
        item.amount = price * quantity;
        item.discountAmount = 0;
        return item;
    }

    void setDiscountAmount(int value) {
        if (value < 0 || value > amount) {
            throw new BusinessRuleException("Số tiền giảm của dòng hóa đơn không hợp lệ.");
        }
        discountAmount = value;
    }

    void attachTo(Invoice owner) {
        if (invoice != null) {
            throw new BusinessRuleException("Dòng hóa đơn đã thuộc một hóa đơn.");
        }
        this.invoice = owner;
    }
}
