package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;

/** Tóm tắt phiếu bảo trì đang mở đính kèm trên dòng thiết bị (F11 T017, contracts/api.md mục 2). */
public record OpenLogDto(
        Long id,
        MaintenanceStatus status,
        LocalDate scheduledDate,
        String issue) {
}
