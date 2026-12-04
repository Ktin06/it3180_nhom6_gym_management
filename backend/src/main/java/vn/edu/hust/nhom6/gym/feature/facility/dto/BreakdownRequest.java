package vn.edu.hust.nhom6.gym.feature.facility.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dữ liệu báo hỏng thiết bị (F11 T026, contracts/api.md mục 6, BR-F11-07). */
public record BreakdownRequest(
        @NotBlank(message = "Mô tả lỗi không được để trống.")
        @Size(max = 1000, message = "Mô tả lỗi tối đa 1.000 ký tự.")
        String issue) {
}
