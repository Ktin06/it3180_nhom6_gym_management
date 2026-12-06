package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionDisplayStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;
import vn.edu.hust.nhom6.gym.feature.promotion.service.PromotionDiscount;

/**
 * Kiểm thử đơn vị công thức tính giảm giá {@link PromotionDiscount} và tình trạng hiển thị
 * {@link Promotion#displayStatus(OffsetDateTime)} (F14 T006, BR-F14-03, BR-F14-13).
 */
class PromotionDiscountTest {

    private static Promotion promo(PromotionType type, int value, Integer maxDiscount,
            OffsetDateTime startAt, OffsetDateTime endAt, Integer usageLimit) {
        return Promotion.create(1L, "TEST01", type, value, maxDiscount, null, startAt, endAt, usageLimit);
    }

    @Test
    @DisplayName("TC-F14.4.1-01a: giảm theo phần trăm có trần maxDiscount (10% của 2.000.000, tối đa 150.000 = 150.000)")
    void percentCappedByMaxDiscount() {
        Promotion p = promo(PromotionType.PERCENT, 10, 150_000,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 100);
        assertThat(PromotionDiscount.compute(p, 2_000_000)).isEqualTo(150_000);
        // Không tràn số int khi tạm tính lớn (200 triệu * 50% > Integer.MAX_VALUE nếu dùng int)
        Promotion high = promo(PromotionType.PERCENT, 50, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), null);
        assertThat(PromotionDiscount.compute(high, 200_000_000)).isEqualTo(100_000_000);
    }

    @Test
    @DisplayName("TC-F14.4.1-02a: phần trăm làm tròn xuống (10% của 999.999 = 99.999)")
    void percentFloorsFractionalVnd() {
        Promotion p = promo(PromotionType.PERCENT, 10, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), null);
        assertThat(PromotionDiscount.compute(p, 999_999)).isEqualTo(99_999);
    }

    @Test
    @DisplayName("TC-F14.4.1-03a: số tiền cố định lớn hơn tạm tính được chặn bằng tạm tính để total >= 0")
    void fixedCappedAtSubtotal() {
        Promotion p = promo(PromotionType.FIXED, 500_000, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), null);
        assertThat(PromotionDiscount.compute(p, 300_000)).isEqualTo(300_000);
        assertThat(PromotionDiscount.compute(p, 0)).isZero();
    }

    @Test
    @DisplayName("TC-F14.3.1-02a: tình trạng hiển thị theo đúng thứ tự ưu tiên INACTIVE > SCHEDULED > EXPIRED > USED_UP > RUNNING")
    void displayStatusPriorityWithFixedClock() {
        OffsetDateTime now = OffsetDateTime.parse("2026-12-02T10:00:00+07:00");

        Promotion scheduled = promo(PromotionType.FIXED, 50_000, null,
            OffsetDateTime.parse("2026-12-05T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), null);
        Promotion running = promo(PromotionType.FIXED, 50_000, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 10);
        Promotion expired = promo(PromotionType.FIXED, 50_000, null,
            OffsetDateTime.parse("2026-11-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-01T23:59:00+07:00"), 5);
        Promotion usedUp = promo(PromotionType.FIXED, 50_000, null,
            OffsetDateTime.parse("2026-12-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-31T23:59:00+07:00"), 2);
        usedUp.incrementUsedCount();
        usedUp.incrementUsedCount();
        Promotion inactive = promo(PromotionType.FIXED, 50_000, null,
            OffsetDateTime.parse("2026-11-01T00:00:00+07:00"),
            OffsetDateTime.parse("2026-12-01T23:59:00+07:00"), 1);
        inactive.deactivate();

        assertThat(scheduled.displayStatus(now)).isEqualTo(PromotionDisplayStatus.SCHEDULED);
        assertThat(running.displayStatus(now)).isEqualTo(PromotionDisplayStatus.RUNNING);
        assertThat(expired.displayStatus(now)).isEqualTo(PromotionDisplayStatus.EXPIRED);
        assertThat(usedUp.displayStatus(now)).isEqualTo(PromotionDisplayStatus.USED_UP);
        assertThat(inactive.displayStatus(now)).isEqualTo(PromotionDisplayStatus.INACTIVE);
    }
}
