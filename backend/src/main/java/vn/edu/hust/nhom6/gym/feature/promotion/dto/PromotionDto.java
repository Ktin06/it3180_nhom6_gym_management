package vn.edu.hust.nhom6.gym.feature.promotion.dto;

import java.time.OffsetDateTime;

import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionDisplayStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;

/** Thông tin mã khuyến mãi trả về từ API quản lý mã (F14 T011, contracts/api.md mục 1–6). */
public record PromotionDto(
        Long id,
        String code,
        PromotionType type,
        Integer value,
        Integer maxDiscount,
        Integer minAmount,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        Integer usageLimit,
        Integer usedCount,
        Integer remainingUses,
        Long branchId,
        String branchName,
        PromotionStatus status,
        PromotionDisplayStatus displayStatus,
        Integer version,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public static PromotionDto of(Promotion p, String branchName, OffsetDateTime now) {
        return new PromotionDto(
            p.getId(),
            p.getCode(),
            p.getType(),
            p.getValue(),
            p.getMaxDiscount(),
            p.getMinAmount(),
            p.getStartAt().atZoneSameInstant(VnTime.ZONE).toOffsetDateTime(),
            p.getEndAt().atZoneSameInstant(VnTime.ZONE).toOffsetDateTime(),
            p.getUsageLimit(),
            p.getUsedCount(),
            p.remainingUses(),
            p.getBranchId(),
            branchName,
            p.getStatus(),
            p.displayStatus(now),
            p.getVersion(),
            p.getCreatedAt(),
            p.getUpdatedAt());
    }
}
