package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu sửa thông tin thiết bị (F11 T021, contracts/api.md mục 4).
 *
 * <p>Không chứa {@code status} và {@code branchId}; nếu client gửi kèm thì Jackson bỏ qua (BR-F11-05, AC-F11.2.1-05).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EquipmentUpdateRequest(
        @NotBlank(message = "Tên thiết bị không được để trống.")
        @Size(max = 255, message = "Tên thiết bị tối đa 255 ký tự.")
        String name,

        @Size(max = 50, message = "Mã tài sản tối đa 50 ký tự.")
        String code,

        @Size(max = 50, message = "Loại thiết bị tối đa 50 ký tự.")
        String type,

        @Positive(message = "ID phòng phải lớn hơn 0.")
        Long roomId,

        LocalDate purchasedAt) {
}
