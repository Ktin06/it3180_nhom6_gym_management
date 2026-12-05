package vn.edu.hust.nhom6.gym.feature.promotion.dto;

import java.util.List;

import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItem;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItemType;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceStatus;

/** Phản hồi áp mã hoặc gỡ mã trên hóa đơn chờ (F14 T026, contracts/api.md mục 7, 8). */
public record InvoiceDiscountDto(
        Long invoiceId,
        String invoiceCode,
        InvoiceStatus status,
        Long promotionId,
        String promotionCode,
        Integer subtotal,
        Integer discount,
        Integer total,
        List<ItemDiscountDto> items) {

    public record ItemDiscountDto(
            Long id,
            InvoiceItemType itemType,
            String description,
            Integer amount,
            Integer discountAmount) {
        public static ItemDiscountDto of(InvoiceItem item) {
            return new ItemDiscountDto(
                item.getId(),
                item.getItemType(),
                item.getDescription(),
                item.getAmount(),
                item.getDiscountAmount());
        }
    }

    public static InvoiceDiscountDto of(Invoice invoice, String promotionCode) {
        List<ItemDiscountDto> lineItems = invoice.getItems().stream()
            .map(ItemDiscountDto::of)
            .toList();
        return new InvoiceDiscountDto(
            invoice.getId(),
            invoice.getCode(),
            invoice.getStatus(),
            invoice.getPromotionId(),
            promotionCode,
            invoice.getSubtotal(),
            invoice.getDiscount(),
            invoice.getTotal(),
            lineItems);
    }
}
