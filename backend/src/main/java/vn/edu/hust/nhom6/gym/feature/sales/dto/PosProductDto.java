package vn.edu.hust.nhom6.gym.feature.sales.dto;

import vn.edu.hust.nhom6.gym.feature.sales.repository.InventoryRepository.PosProductProjection;

/** Sản phẩm đang bán kèm số tồn chi nhánh cho màn hình POS (UC-F12.5, API 11). */
public record PosProductDto(
        Long productId,
        String sku,
        String name,
        String unit,
        Integer price,
        Integer quantity) {

    public static PosProductDto from(PosProductProjection row) {
        return new PosProductDto(
                row.getProductId(),
                row.getSku(),
                row.getName(),
                row.getUnit(),
                row.getPrice(),
                row.getQuantity());
    }
}
