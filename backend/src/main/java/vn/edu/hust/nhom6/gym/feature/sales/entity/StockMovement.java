package vn.edu.hust.nhom6.gym.feature.sales.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/** Lịch sử biến động kho ({@code stock_movements}, chỉ thêm, không sửa). */
@Getter
@NoArgsConstructor
@Entity
@Table(name = "stock_movements")
public class StockMovement extends BaseEntity {

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private StockMovementType type;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "unit_cost")
    private Integer unitCost;

    @Column(name = "note")
    private String note;

    public static StockMovement stockIn(
            Long branchId, Long productId, Long createdBy, int quantity, Integer unitCost, String note) {
        StockMovement m = new StockMovement();
        m.branchId = branchId;
        m.productId = productId;
        m.createdBy = createdBy;
        m.type = StockMovementType.IN;
        m.quantity = quantity;
        m.unitCost = unitCost;
        m.note = note;
        return m;
    }

    public static StockMovement stockOut(
            Long branchId, Long productId, Long invoiceId, Long createdBy, int quantity) {
        StockMovement m = new StockMovement();
        m.branchId = branchId;
        m.productId = productId;
        m.invoiceId = invoiceId;
        m.createdBy = createdBy;
        m.type = StockMovementType.OUT;
        m.quantity = quantity;
        return m;
    }

    public static StockMovement adjust(
            Long branchId, Long productId, Long createdBy, int change, String note) {
        StockMovement m = new StockMovement();
        m.branchId = branchId;
        m.productId = productId;
        m.createdBy = createdBy;
        m.type = StockMovementType.ADJUST;
        m.quantity = change;
        m.note = note;
        return m;
    }
}
