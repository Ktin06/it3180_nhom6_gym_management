package vn.edu.hust.nhom6.gym.feature.promotion.dto;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import tools.jackson.databind.annotation.JsonDeserialize;
import vn.edu.hust.nhom6.gym.common.json.StrictIntegerDeserializer;
import vn.edu.hust.nhom6.gym.common.json.StrictLongDeserializer;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;

/**
 * Dữ liệu tạo mã giảm giá mới (F14 T011, contracts/api.md mục 1, data-model.md mục 4).
 *
 * <p>{@code branchId} chỉ có tác dụng với chủ chuỗi ({@code null} = toàn chuỗi); quản lý chi nhánh gửi kèm sẽ bị bỏ qua.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreatePromotionRequest(
        @NotBlank(message = "Mã khuyến mãi không được để trống.")
        String code,

        @NotNull(message = "Loại khuyến mãi không được để trống.")
        PromotionType type,

        @NotNull(message = "Giá trị giảm không được để trống.")
        @Min(value = 0, message = "Giá trị giảm không được âm.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer value,

        @Min(value = 0, message = "Mức giảm tối đa không được âm.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer maxDiscount,

        @Min(value = 0, message = "Giá trị hóa đơn tối thiểu không được âm.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer minAmount,

        @NotNull(message = "Thời điểm bắt đầu không được để trống.")
        OffsetDateTime startAt,

        @NotNull(message = "Thời điểm kết thúc không được để trống.")
        OffsetDateTime endAt,

        @Min(value = 0, message = "Số lượt tối đa không được âm.")
        @JsonDeserialize(using = StrictIntegerDeserializer.class)
        Integer usageLimit,

        @Positive(message = "ID chi nhánh phải lớn hơn 0.")
        @JsonDeserialize(using = StrictLongDeserializer.class)
        Long branchId) {
}
