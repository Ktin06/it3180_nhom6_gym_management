package vn.edu.hust.nhom6.gym.feature.promotion.service;

import java.text.NumberFormat;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceItemType;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.InvoiceDiscountDto;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.repository.PromotionRepository;

/**
 * Nghiệp vụ áp mã và gỡ mã khuyến mãi trên hóa đơn chờ thanh toán (F14 T027, T031; UC-F14.4, UC-F14.5; research R3–R5,
 * R10).
 *
 * <p>Mọi thay đổi số tiền trên hóa đơn đi qua {@link Invoice#applyDiscount(Long, int)},
 * {@link Invoice#clearDiscount()} và {@link InvoiceService#saveDiscount(Invoice)} của N2.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvoicePromotionService {
    static final String ONLY_PENDING_APPLY = "Chỉ áp mã cho hóa đơn đang chờ thanh toán.";
    static final String TRANSFER_FEE_FORBIDDEN = "Không áp mã khuyến mãi cho hóa đơn phí chuyển nhượng.";
    static final String ALREADY_HAS_PROMOTION = "Hóa đơn đã áp một mã khuyến mãi. Gỡ mã cũ trước khi áp mã khác.";
    static final String PROMOTION_NOT_FOUND = "Mã khuyến mãi không tồn tại.";
    static final String PROMOTION_INACTIVE = "Mã khuyến mãi đã ngừng áp dụng.";
    static final String PROMOTION_NOT_STARTED = "Mã khuyến mãi chưa đến thời gian áp dụng.";
    static final String PROMOTION_EXPIRED = "Mã khuyến mãi đã hết hạn.";
    static final String PROMOTION_WRONG_BRANCH = "Mã khuyến mãi không áp dụng tại chi nhánh này.";
    static final String PROMOTION_USED_UP = "Mã khuyến mãi đã hết lượt sử dụng.";
    static final String ZERO_DISCOUNT = "Hóa đơn không có số tiền để giảm.";
    static final String ONLY_PENDING_REMOVE = "Chỉ gỡ mã khỏi hóa đơn đang chờ thanh toán.";
    static final String NO_PROMOTION_APPLIED = "Hóa đơn chưa áp mã khuyến mãi.";

    private final InvoiceService invoiceService;
    private final PromotionRepository promotions;
    private final PromotionUsageService usageService;
    private final AuditLogService auditLogs;
    private final VnTime vnTime;

    /**
     * Áp mã khuyến mãi vào hóa đơn chờ theo đúng thứ tự kiểm tra BR-F14-04 (UC-F14.4).
     * Khóa bi quan dòng mã ({@code findByCodeForUpdate}) để hai hóa đơn tranh lượt cuối chạy lần lượt (BR-F14-12).
     */
    @Transactional
    public InvoiceDiscountDto apply(CurrentUser me, Long invoiceId, String rawCode) {
        String code = PromotionCodes.normalize(rawCode);
        Invoice invoice = invoiceService.getInScope(invoiceId, me);

        // BR-F14-04 a: điều kiện trên hóa đơn
        if (!invoice.isPending()) {
            throw new BusinessRuleException(ONLY_PENDING_APPLY);
        }
        invoiceService.requireWithinPaymentDeadline(invoice);
        if (invoice.hasItemType(InvoiceItemType.TRANSFER_FEE)) {
            throw new BusinessRuleException(TRANSFER_FEE_FORBIDDEN);
        }
        if (invoice.getPromotionId() != null) {
            throw new BusinessRuleException(ALREADY_HAS_PROMOTION);
        }

        // BR-F14-04 b: khóa dòng mã và kiểm điều kiện trên mã
        Promotion promo = promotions.findByCodeForUpdate(code)
            .orElseThrow(() -> new BusinessRuleException(PROMOTION_NOT_FOUND));
        if (promo.getStatus() != PromotionStatus.ACTIVE) {
            throw new BusinessRuleException(PROMOTION_INACTIVE);
        }
        OffsetDateTime now = vnTime.now();
        if (now.toInstant().isBefore(promo.getStartAt().toInstant())) {
            throw new BusinessRuleException(PROMOTION_NOT_STARTED);
        }
        if (now.toInstant().isAfter(promo.getEndAt().toInstant())) {
            throw new BusinessRuleException(PROMOTION_EXPIRED);
        }
        if (promo.getBranchId() != null && !promo.getBranchId().equals(invoice.getBranchId())) {
            throw new BusinessRuleException(PROMOTION_WRONG_BRANCH);
        }
        if (promo.getUsageLimit() != null && promo.getUsedCount() >= promo.getUsageLimit()) {
            throw new BusinessRuleException(PROMOTION_USED_UP);
        }
        if (promo.getMinAmount() != null && invoice.getSubtotal() < promo.getMinAmount()) {
            throw new BusinessRuleException(
                "Hóa đơn chưa đạt giá trị tối thiểu " + formatVnd(promo.getMinAmount()) + " đ để dùng mã này.");
        }

        int discount = PromotionDiscount.compute(promo, invoice.getSubtotal());
        if (discount <= 0) {
            throw new BusinessRuleException(ZERO_DISCOUNT);
        }

        invoice.applyDiscount(promo.getId(), discount);
        Invoice savedInvoice = invoiceService.saveDiscount(invoice);
        promo.incrementUsedCount();
        promotions.saveAndFlush(promo);

        Map<String, Object> auditNew = new LinkedHashMap<>();
        auditNew.put("promotionCode", promo.getCode());
        auditNew.put("discount", discount);
        auditNew.put("total", savedInvoice.getTotal());
        auditLogs.record("APPLY_PROMOTION", "invoices", savedInvoice.getId(), savedInvoice.getBranchId(),
            null, auditNew);

        return InvoiceDiscountDto.of(savedInvoice, promo.getCode());
    }

    /** Gỡ mã đã áp khỏi hóa đơn chờ và trả lại một lượt dùng (UC-F14.5, BR-F14-07). */
    @Transactional
    public InvoiceDiscountDto remove(CurrentUser me, Long invoiceId) {
        Invoice invoice = invoiceService.getInScope(invoiceId, me);
        if (!invoice.isPending()) {
            throw new BusinessRuleException(ONLY_PENDING_REMOVE);
        }
        if (invoice.getPromotionId() == null) {
            throw new BusinessRuleException(NO_PROMOTION_APPLIED);
        }

        Long promotionId = invoice.getPromotionId();
        int oldDiscount = invoice.getDiscount();

        // Khóa/cập nhật invoices trước rồi mới khóa promotions một lần để cùng thứ tự khóa với InvoiceService.cancel().
        invoice.clearDiscount();
        Invoice savedInvoice = invoiceService.saveDiscount(invoice);
        String promotionCode = usageService.releaseAndGetCode(promotionId);

        Map<String, Object> auditOld = new LinkedHashMap<>();
        auditOld.put("promotionCode", promotionCode);
        auditOld.put("discount", oldDiscount);
        auditLogs.record("REMOVE_PROMOTION", "invoices", savedInvoice.getId(), savedInvoice.getBranchId(),
            auditOld, null);

        return InvoiceDiscountDto.of(savedInvoice, null);
    }

    static String formatVnd(int amount) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"));
        return nf.format(amount).replace(',', '.');
    }
}
