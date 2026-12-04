package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;

import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;

/** Thông tin thiết bị trả về từ các API quản lý và tra cứu thiết bị (F11 T017, contracts/api.md mục 2–5). */
public record EquipmentDto(
        Long id,
        Long branchId,
        String code,
        String name,
        String type,
        Long roomId,
        String roomName,
        EquipmentStatus status,
        LocalDate purchasedAt,
        OpenLogDto openLog) {
}
