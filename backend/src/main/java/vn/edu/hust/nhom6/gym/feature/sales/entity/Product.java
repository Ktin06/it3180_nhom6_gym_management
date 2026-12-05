package vn.edu.hust.nhom6.gym.feature.sales.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/** Danh mục sản phẩm dùng chung toàn chuỗi ({@code products}, không có {@code @Version}). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "products")
public class Product extends BaseEntity {

    @Column(name = "sku", nullable = false, unique = true, length = 50)
    private String sku;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "price", nullable = false)
    private Integer price;

    @Column(name = "unit", length = 20)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProductStatus status = ProductStatus.ACTIVE;

    public Product(String sku, String name, Integer price, String unit) {
        this.sku = sku;
        this.name = name;
        this.price = price;
        this.unit = unit;
        this.status = ProductStatus.ACTIVE;
    }
}
