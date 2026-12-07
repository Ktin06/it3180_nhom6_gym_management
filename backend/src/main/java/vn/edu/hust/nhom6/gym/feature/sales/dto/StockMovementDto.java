package vn.edu.hust.nhom6.gym.feature.sales.dto;

import java.time.OffsetDateTime;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovement;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovementType;

/** Thông tin một dòng biến động kho ({@code stock_movements}). */
public record StockMovementDto(
        Long id,
        Long branchId,
        Long productId,
        String productName,
        StockMovementType type,
        Integer quantity,
        Integer signedQuantity,
        Integer unitCost,
        Long invoiceId,
        String invoiceCode,
        String note,
        Long createdBy,
        String createdByName,
        OffsetDateTime createdAt,
        Integer quantityAfter
) {
    public static StockMovementDto from(
            StockMovement movement,
            String productName,
            String invoiceCode,
            String createdByName,
            Integer quantityAfter) {
        int signed = switch (movement.getType()) {
            case IN, ADJUST -> movement.getQuantity();
            case OUT -> -movement.getQuantity();
        };
        return new StockMovementDto(
                movement.getId(),
                movement.getBranchId(),
                movement.getProductId(),
                productName,
                movement.getType(),
                movement.getQuantity(),
                signed,
                movement.getUnitCost(),
                movement.getInvoiceId(),
                invoiceCode,
                movement.getNote(),
                movement.getCreatedBy(),
                createdByName,
                movement.getCreatedAt(),
                quantityAfter);
    }
}
