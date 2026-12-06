package vn.edu.hust.nhom6.gym.feature.promotion.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Mã giảm giá / khuyến mãi (bảng {@code promotions}, V6_04, F14 T003–T004).
 *
 * <p>Không xóa cứng: ngừng sử dụng đặt {@code status = INACTIVE}. {@code branch_id = null} là mã toàn chuỗi.
 * Khóa lạc quan {@code @Version} bảo vệ thao tác sửa; thao tác áp/gỡ/trả lượt dùng khóa bi quan ở repository (R5).
 */
@Entity
@Table(name = "promotions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Promotion extends BaseEntity {

    @Column(name = "branch_id", updatable = false)
    private Long branchId;

    @Column(name = "code", nullable = false, length = 50, unique = true, updatable = false)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private PromotionType type;

    @Column(name = "value", nullable = false)
    private Integer value;

    @Column(name = "max_discount")
    private Integer maxDiscount;

    @Column(name = "min_amount")
    private Integer minAmount;

    @Column(name = "start_at", nullable = false)
    private OffsetDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private OffsetDateTime endAt;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    private Integer usedCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PromotionStatus status;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    public static Promotion create(Long branchId, String code, PromotionType type, Integer value,
            Integer maxDiscount, Integer minAmount, OffsetDateTime startAt, OffsetDateTime endAt,
            Integer usageLimit) {
        Promotion p = new Promotion();
        p.branchId = branchId;
        p.code = code;
        p.type = type;
        p.value = value;
        p.maxDiscount = maxDiscount;
        p.minAmount = minAmount;
        p.startAt = startAt;
        p.endAt = endAt;
        p.usageLimit = usageLimit;
        p.usedCount = 0;
        p.status = PromotionStatus.ACTIVE;
        return p;
    }

    public void update(PromotionType type, Integer value, Integer maxDiscount, Integer minAmount,
            OffsetDateTime startAt, OffsetDateTime endAt, Integer usageLimit) {
        this.type = type;
        this.value = value;
        this.maxDiscount = maxDiscount;
        this.minAmount = minAmount;
        this.startAt = startAt;
        this.endAt = endAt;
        this.usageLimit = usageLimit;
    }

    public void deactivate() {
        this.status = PromotionStatus.INACTIVE;
    }

    public void activate() {
        this.status = PromotionStatus.ACTIVE;
    }

    public void incrementUsedCount() {
        this.usedCount = this.usedCount + 1;
    }

    /** Trả lại 1 lượt dùng khi gỡ mã hoặc hủy hóa đơn chờ; không bao giờ giảm dưới 0 (research R4). */
    public void decrementUsedCount() {
        if (this.usedCount > 0) {
            this.usedCount = this.usedCount - 1;
        }
    }

    public Integer remainingUses() {
        if (usageLimit == null) {
            return null;
        }
        return Math.max(0, usageLimit - usedCount);
    }

    /** Tình trạng hiển thị tính tại thời điểm {@code now} theo đúng thứ tự ưu tiên BR-F14-13. */
    public PromotionDisplayStatus displayStatus(OffsetDateTime now) {
        if (status == PromotionStatus.INACTIVE) {
            return PromotionDisplayStatus.INACTIVE;
        }
        if (now.isBefore(startAt)) {
            return PromotionDisplayStatus.SCHEDULED;
        }
        if (now.isAfter(endAt)) {
            return PromotionDisplayStatus.EXPIRED;
        }
        if (usageLimit != null && usedCount >= usageLimit) {
            return PromotionDisplayStatus.USED_UP;
        }
        return PromotionDisplayStatus.RUNNING;
    }
}
