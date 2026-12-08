package vn.edu.hust.nhom6.gym.feature.promotion.dto;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;

/**
 * Dữ liệu sửa mã giảm giá (F14 T016, contracts/api.md mục 2).
 *
 * <p>Không có {@code code}, {@code branchId}, {@code usedCount}, {@code status}; bắt buộc {@code version} để kiểm tra
 * khóa lạc quan (BR-F14-12).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UpdatePromotionRequest(
        @NotNull(message = "Loại khuyến mãi không được để trống.")
        PromotionType type,

        @NotNull(message = "Giá trị giảm không được để trống.")
        @Min(value = 0, message = "Giá trị giảm không được âm.")
        Integer value,

        @Min(value = 0, message = "Mức giảm tối đa không được âm.")
        Integer maxDiscount,

        @Min(value = 0, message = "Giá trị hóa đơn tối thiểu không được âm.")
        Integer minAmount,

        @NotNull(message = "Thời điểm bắt đầu không được để trống.")
        OffsetDateTime startAt,

        @NotNull(message = "Thời điểm kết thúc không được để trống.")
        OffsetDateTime endAt,

        @Min(value = 0, message = "Số lượt tối đa không được âm.")
        Integer usageLimit,

        @NotNull(message = "Thiếu phiên bản dữ liệu (version).")
        @Min(value = 0, message = "Phiên bản dữ liệu không hợp lệ.")
        Integer version) {
}
