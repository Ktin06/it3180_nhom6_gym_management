package vn.edu.hust.nhom6.gym.feature.invoice.entity;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;

/**
 * Hóa đơn (bảng {@code invoices}, F5). Map đủ mọi cột theo ERD, kể cả cột của thu tiền ({@code paid_at})
 * và hoàn tiền ({@code refunded_*}), để S2-09, S2-38 chỉ thêm hàm nghiệp vụ, không sửa phần ánh xạ.
 *
 * <p>Số tiền luôn tính ở server (S7): tổng được dựng từ các dòng, không nhận từ client.
 */
@Entity
@Table(name = "invoices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invoice extends BaseEntity {

    /** {@code HD} + 6 chữ số, sinh từ {@code invoice_code_seq} (V9_05). */
    @Column(nullable = false, length = 30, unique = true)
    private String code;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    /** Rỗng với khách lẻ (F12); bắt buộc với PACKAGE/TRANSFER_FEE. Báo cáo dùng LEFT JOIN members. */
    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceSource source;

    /** F14 (v3); ở v1 luôn rỗng. */
    @Column(name = "promotion_id")
    private Long promotionId;

    @Column(nullable = false)
    private Integer subtotal;

    @Column(nullable = false)
    private Integer discount;

    /** {@code subtotal - discount} (CHECK {@code ck_invoices_amounts}). */
    @Column(nullable = false)
    private Integer total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(name = "refunded_by")
    private Long refundedBy;

    @Column(name = "refunded_at")
    private OffsetDateTime refundedAt;

    @Column(name = "refund_reason", columnDefinition = "text")
    private String refundReason;

    @Version
    @Column(nullable = false)
    private Integer version;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<InvoiceItem> items = new ArrayList<>();

    /** Dựng aggregate mới; InvoiceService chịu trách nhiệm lưu và tạo membership cho các dòng PACKAGE. */
    public static Invoice pendingWithItems(String code, Long branchId, Long memberId, Long createdBy,
            InvoiceSource source, List<InvoiceItem> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessRuleException("Danh sách dòng hóa đơn không được để trống.");
        }
        Invoice invoice = new Invoice();
        invoice.code = code;
        invoice.branchId = branchId;
        invoice.memberId = memberId;
        invoice.createdBy = createdBy;
        invoice.source = source;
        invoice.subtotal = 0;
        invoice.discount = 0;
        invoice.total = 0;
        invoice.status = InvoiceStatus.PENDING;
        items.forEach(invoice::addItem);
        return invoice;
    }

    /** Thêm dòng trước khi áp giảm; kiểm tra trước khi thay đổi collection và tổng. */
    InvoiceItem addItem(InvoiceItem item) {
        if (item == null) {
            throw new BusinessRuleException("Dòng hóa đơn không được để trống.");
        }
        requireDiscountPending();
        if (promotionId != null || discount != 0 || item.getDiscountAmount() != 0) {
            throw new BusinessRuleException("Không thể thêm dòng vào hóa đơn đã áp giảm giá.");
        }
        if (memberId == null && item.getItemType() != InvoiceItemType.PRODUCT) {
            throw new BusinessRuleException("Hóa đơn gói tập hoặc phí chuyển nhượng phải có hội viên.");
        }
        long nextSubtotal = (long) subtotal + item.getAmount();
        if (nextSubtotal > Integer.MAX_VALUE) {
            throw new BusinessRuleException("Tổng tiền hóa đơn vượt giới hạn cho phép.");
        }
        item.attachTo(this);
        items.add(item);
        subtotal = (int) nextSubtotal;
        total = subtotal;
        return item;
    }

    /**
     * Áp tiền giảm đã được F14 kiểm/tính, chỉ trên PENDING chưa có mã hoặc khoản giảm.
     * promotionId có thể null cho khoản giảm nội bộ lúc tạo. Không kiểm hiệu lực mã tại đây.
     *
     * <p>Mỗi dòng nhận floor(discount * amount / subtotal), dùng long để tránh tràn số.
     * Phần dư ưu tiên amount lớn nhất, hòa thì id nhỏ nhất; nếu dư vượt phần tiền còn lại
     * của dòng thì chuyển sang dòng kế tiếp để luôn giữ {@code discountAmount <= amount}.
     * Các dòng phải được persist trước khi chia để tie-break theo ID ổn định.
     * subtotal = 0 chỉ chấp nhận discount = 0. Tính xong toàn bộ rồi mới cập nhật entity.
     */
    public void applyDiscount(Long promotionId, int discount) {
        requireDiscountPending();
        if (hasItemType(InvoiceItemType.TRANSFER_FEE) && (discount > 0 || promotionId != null)) {
            throw new BusinessRuleException("Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng.");
        }
        if (this.promotionId != null || this.discount != 0) {
            throw new BusinessRuleException("Hóa đơn đã có giảm giá. Vui lòng gỡ trước khi áp lại.");
        }
        if (items.isEmpty() || discount < 0 || discount > subtotal || (promotionId != null && promotionId <= 0)) {
            throw new BusinessRuleException("Số tiền giảm hoặc mã khuyến mãi không hợp lệ.");
        }
        List<InvoiceItem> ordered = items.stream().sorted(Comparator
            .comparingInt(InvoiceItem::getAmount).reversed()
            .thenComparing(InvoiceItem::getId, Comparator.nullsLast(Comparator.naturalOrder()))).toList();
        if (discount > 0 && ordered.stream().anyMatch(i -> i.getId() == null)) {
            throw new BusinessRuleException("Cần lưu các dòng hóa đơn trước khi phân bổ giảm giá.");
        }
        int[] allocated = new int[ordered.size()];
        int remainder = discount;
        for (int i = 0; i < ordered.size(); i++) {
            allocated[i] = subtotal == 0 ? 0 : (int) ((long) discount * ordered.get(i).getAmount() / subtotal);
            remainder -= allocated[i];
        }
        for (int i = 0; i < ordered.size() && remainder > 0; i++) {
            int extra = Math.min(remainder, ordered.get(i).getAmount() - allocated[i]);
            allocated[i] += extra;
            remainder -= extra;
        }
        for (int i = 0; i < ordered.size(); i++) {
            ordered.get(i).setDiscountAmount(allocated[i]);
        }
        this.promotionId = promotionId;
        this.discount = discount;
        this.total = subtotal - discount;
    }

    /** Gỡ mọi khoản giảm trên PENDING; F14 quản lí lượt dùng mã trong cùng transaction. */
    public void clearDiscount() {
        requireDiscountPending();
        items.forEach(i -> i.setDiscountAmount(0));
        promotionId = null;
        discount = 0;
        total = subtotal;
    }

    /** F14 dùng để từ chối áp mã cho hóa đơn có TRANSFER_FEE. */
    public boolean hasItemType(InvoiceItemType type) {
        return items.stream().anyMatch(i -> i.getItemType() == type);
    }

    private void requireDiscountPending() {
        if (!isPending()) {
            throw new BusinessRuleException("Chỉ có thể thay đổi dòng hoặc giảm giá của hóa đơn chờ thanh toán.");
        }
    }

    /**
     * PENDING → PAID (UC-F5.2 bước 5c). Nơi gọi đã kiểm tra trạng thái và trả 422; ở đây chỉ chặn lỗi lập trình.
     *
     * @param paidAt thời điểm xác nhận thu tiền, UTC
     */
    public void markPaid(OffsetDateTime paidAt) {
        requirePending();
        this.status = InvoiceStatus.PAID;
        this.paidAt = paidAt;
    }

    /** PENDING → CANCELLED (UC-F5.3 luồng A1). Gói PENDING đi kèm do {@code MembershipService} hủy. */
    public void cancel() {
        requirePending();
        this.status = InvoiceStatus.CANCELLED;
    }

    /**
     * PAID → REFUNDED (UC-F5.5 bước 5b). Nơi gọi đã kiểm tra trạng thái và trả 422 E6; ở đây chỉ chặn lỗi lập trình.
     *
     * @param refundedBy {@code users.id} quản lý duyệt hoàn tiền
     * @param refundedAt thời điểm hoàn tiền, UTC
     * @param reason lý do đã cắt khoảng trắng, không rỗng
     */
    public void markRefunded(Long refundedBy, OffsetDateTime refundedAt, String reason) {
        if (status != InvoiceStatus.PAID) {
            throw new IllegalStateException("Hóa đơn " + code + " không ở trạng thái PAID: " + status);
        }
        this.status = InvoiceStatus.REFUNDED;
        this.refundedBy = refundedBy;
        this.refundedAt = refundedAt;
        this.refundReason = reason;
    }

    public boolean isPending() {
        return status == InvoiceStatus.PENDING;
    }

    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("Hóa đơn " + code + " không ở trạng thái PENDING: " + status);
        }
    }

    public List<InvoiceItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
