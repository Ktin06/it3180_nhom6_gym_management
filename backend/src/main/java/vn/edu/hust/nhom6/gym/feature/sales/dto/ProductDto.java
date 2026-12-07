package vn.edu.hust.nhom6.gym.feature.sales.dto;

import java.time.OffsetDateTime;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;

/** Thông tin sản phẩm trả về cho API danh mục. */
public record ProductDto(
        Long id,
        String sku,
        String name,
        String unit,
        Integer price,
        ProductStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ProductDto from(Product p) {
        return new ProductDto(
                p.getId(),
                p.getSku(),
                p.getName(),
                p.getUnit(),
                p.getPrice(),
                p.getStatus(),
                p.getCreatedAt(),
                p.getUpdatedAt());
    }
}
