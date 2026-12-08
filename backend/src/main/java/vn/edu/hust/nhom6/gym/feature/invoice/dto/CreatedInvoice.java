package vn.edu.hust.nhom6.gym.feature.invoice.dto;

import java.util.List;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;

/** Kết quả nội bộ; memberships theo thứ tự các dòng PACKAGE, mỗi membership giữ invoiceItemId. */
public record CreatedInvoice(Invoice invoice, List<Membership> memberships) {
    public CreatedInvoice {
        memberships = List.copyOf(memberships);
    }
}
