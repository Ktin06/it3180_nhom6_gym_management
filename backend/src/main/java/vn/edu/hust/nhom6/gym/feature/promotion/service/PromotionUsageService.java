package vn.edu.hust.nhom6.gym.feature.promotion.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.promotion.repository.PromotionRepository;

/**
 * Dịch vụ trả lại lượt dùng mã khuyến mãi trong cùng giao dịch (F14 T031, BR-F14-07, research R4).
 *
 * <p>Cố tình chỉ phụ thuộc {@link PromotionRepository} (không gọi {@code InvoiceService}) để tránh vòng phụ thuộc
 * bean khi {@code InvoiceService.cancel} (F5) và {@code PortalInvoiceService.cancelIfPending} (F7) gọi hàm này
 * lúc hủy hóa đơn chờ (S3-48 / T045).
 */
@Service
@RequiredArgsConstructor
public class PromotionUsageService {
    private final PromotionRepository promotions;

    /**
     * Khóa dòng mã khuyến mãi và giảm {@code used_count} đi 1 (không xuống dưới 0).
     * Bắt buộc chạy bên trong giao dịch có sẵn ({@link Propagation#MANDATORY}).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void release(Long promotionId) {
        releaseAndGetCode(promotionId);
    }

    /**
     * Khóa dòng mã khuyến mãi đúng một lần, giảm {@code used_count} đi 1 (không xuống dưới 0) và trả mã để ghi nhật ký.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    String releaseAndGetCode(Long promotionId) {
        if (promotionId == null) {
            return null;
        }
        return promotions.findByIdForUpdate(promotionId)
            .map(promo -> {
                promo.decrementUsedCount();
                promotions.saveAndFlush(promo);
                return promo.getCode();
            })
            .orElse(null);
    }
}
