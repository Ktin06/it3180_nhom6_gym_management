package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Dữ liệu hoàn tất phiếu bảo trì kèm chi phí tùy chọn (F11 T030, contracts/api.md mục 12, BR-F11-09). */
public record CompleteRequest(
        @NotNull(message = "Ngày hoàn tất không được để trống.")
        LocalDate completedDate,

        @Min(value = 0, message = "Chi phí bảo trì không được âm.")
        Integer cost) {
}
