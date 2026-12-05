package vn.edu.hust.nhom6.gym.feature.promotion.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu áp mã khuyến mãi lên hóa đơn chờ (F14 T026, contracts/api.md mục 7).
 *
 * <p>Chỉ nhận {@code code}; mọi trường lạ như {@code discount} hay {@code total} từ trình duyệt đều bị bỏ qua (S7,
 * AC-F14.4.1-13).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApplyPromotionRequest(
        @NotBlank(message = "Mã khuyến mãi không được để trống.")
        @Size(max = 50, message = "Mã khuyến mãi tối đa 50 ký tự.")
        String code) {
}
