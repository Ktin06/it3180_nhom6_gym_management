package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dữ liệu quản lý tạo lịch bảo trì cho máy chưa có phiếu mở (F11 T034, contracts/api.md mục 7, BR-F11-14). */
public record PlanMaintenanceRequest(
        @NotBlank(message = "Nội dung bảo trì không được để trống.")
        @Size(max = 1000, message = "Nội dung bảo trì tối đa 1.000 ký tự.")
        String issue,

        @NotNull(message = "Ngày hẹn bảo trì không được để trống.")
        LocalDate scheduledDate) {
}
