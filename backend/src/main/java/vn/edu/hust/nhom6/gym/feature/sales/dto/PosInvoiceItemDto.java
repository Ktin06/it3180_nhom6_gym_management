package vn.edu.hust.nhom6.gym.feature.sales.dto;

import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItem;

/** Chi tiết một dòng sản phẩm trên hóa đơn POS (UC-F12.5, API 12). */
public record PosInvoiceItemDto(
        Long invoiceItemId,
        Long productId,
        String description,
        Integer quantity,
        Integer unitPrice,
        Integer amount,
        Integer discountAmount) {

    public static PosInvoiceItemDto from(InvoiceItem item) {
        return new PosInvoiceItemDto(
                item.getId(),
                item.getProductId(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getAmount(),
                item.getDiscountAmount());
    }
}
