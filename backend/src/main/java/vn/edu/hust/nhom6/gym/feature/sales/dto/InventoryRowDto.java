package vn.edu.hust.nhom6.gym.feature.sales.dto;

import vn.edu.hust.nhom6.gym.feature.sales.entity.Inventory;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockStatus;

/** Một dòng trong bảng tồn kho chi nhánh ({@code GET /api/v1/inventories}, {@code PUT /api/v1/inventories/min-quantity}). */
public record InventoryRowDto(
        Long productId,
        String sku,
        String name,
        String unit,
        Integer price,
        ProductStatus productStatus,
        Long branchId,
        Integer quantity,
        Integer minQuantity,
        StockStatus stockStatus
) {
    public static InventoryRowDto from(Product product, Inventory inventory) {
        int qty = inventory.getQuantity();
        int min = inventory.getMinQuantity();
        return new InventoryRowDto(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getUnit(),
                product.getPrice(),
                product.getStatus(),
                inventory.getBranchId(),
                qty,
                min,
                StockStatus.of(qty, min));
    }
}
