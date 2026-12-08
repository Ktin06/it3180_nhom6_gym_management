package vn.edu.hust.nhom6.gym.feature.sales.dto;

import java.util.List;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;

/** Hóa đơn bán hàng tại quầy vừa lập (UC-F12.5, API 12). */
public record PosInvoiceDto(
        Long invoiceId,
        String invoiceCode,
        String status,
        List<PosInvoiceItemDto> items,
        Integer subtotal,
        Integer discount,
        Integer total) {

    public static PosInvoiceDto from(Invoice invoice) {
        List<PosInvoiceItemDto> itemDtos = invoice.getItems().stream()
                .map(PosInvoiceItemDto::from)
                .toList();
        return new PosInvoiceDto(
                invoice.getId(),
                invoice.getCode(),
                invoice.getStatus().name(),
                itemDtos,
                invoice.getSubtotal(),
                invoice.getDiscount(),
                invoice.getTotal());
    }
}
