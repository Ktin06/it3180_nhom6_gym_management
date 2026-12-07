package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Dữ liệu thêm thiết bị mới (F11 T021, contracts/api.md mục 3).
 *
 * <p>{@code branchId} bắt buộc với chủ chuỗi và bị bỏ qua với quản lý chi nhánh (BR-F11-01).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EquipmentRequest(
        @NotBlank(message = "Tên thiết bị không được để trống.")
        @Size(max = 255, message = "Tên thiết bị tối đa 255 ký tự.")
        String name,

        @Size(max = 50, message = "Mã tài sản tối đa 50 ký tự.")
        String code,

        @Size(max = 50, message = "Loại thiết bị tối đa 50 ký tự.")
        String type,

        @Positive(message = "ID phòng phải lớn hơn 0.")
        Long roomId,

        LocalDate purchasedAt,

        @Positive(message = "ID chi nhánh phải lớn hơn 0.")
        Long branchId) {
}
