package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

/** Dữ liệu hẹn ngày hoặc dời ngày hẹn bảo trì (F11 T030, contracts/api.md mục 10, BR-F11-09). */
public record ScheduleRequest(
        @NotNull(message = "Ngày hẹn bảo trì không được để trống.")
        LocalDate scheduledDate) {
}
