package vn.edu.hust.nhom6.gym.feature.promotion.service;

import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;

/**
 * Tính số tiền giảm giá ở server (F14 T007, S7, BR-F14-03, data-model.md mục 3).
 *
 * <p>Dùng phép nhân kiểu {@code long} để tránh tràn {@code int} khi tạm tính lớn; luôn làm tròn xuống ({@code floor}),
 * áp trần {@code max_discount} (với loại {@code PERCENT}) và không vượt quá tạm tính {@code subtotal}.
 */
public final class PromotionDiscount {
    private PromotionDiscount() {
    }

    public static int compute(Promotion promotion, int subtotal) {
        if (subtotal <= 0) {
            return 0;
        }
        long raw;
        if (promotion.getType() == PromotionType.PERCENT) {
            raw = ((long) subtotal * promotion.getValue()) / 100L;
            if (promotion.getMaxDiscount() != null) {
                raw = Math.min(raw, promotion.getMaxDiscount());
            }
        } else {
            raw = promotion.getValue();
        }
        long capped = Math.min(raw, subtotal);
        return (int) Math.max(0L, capped);
    }
}
