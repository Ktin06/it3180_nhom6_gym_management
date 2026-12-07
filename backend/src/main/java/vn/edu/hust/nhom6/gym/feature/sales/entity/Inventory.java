package vn.edu.hust.nhom6.gym.feature.sales.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/** Tồn kho theo từng chi nhánh và sản phẩm ({@code inventories}). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inventories")
public class Inventory extends BaseEntity {

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 0;

    @Column(name = "min_quantity", nullable = false)
    private Integer minQuantity = 0;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version = 0;

    public Inventory(Long branchId, Long productId) {
        this.branchId = branchId;
        this.productId = productId;
        this.quantity = 0;
        this.minQuantity = 0;
        this.version = 0;
    }
}
