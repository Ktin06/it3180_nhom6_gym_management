package vn.edu.hust.nhom6.gym.feature.facility.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;

/**
 * Thông tin phiếu báo hỏng / bảo trì trả về cho cả lịch sử, lịch bảo trì và các thao tác cập nhật
 * (F11 T026, contracts/api.md mục 6–12, BR-F11-15).
 */
public record MaintenanceLogDto(
        Long id,
        Long equipmentId,
        String equipmentName,
        String equipmentCode,
        String roomName,
        EquipmentStatus equipmentStatus,
        String issue,
        MaintenanceStatus status,
        Long reportedBy,
        String reportedByName,
        LocalDate reportedDate,
        LocalDate scheduledDate,
        LocalDate completedDate,
        Integer cost,
        OffsetDateTime createdAt) {

    /** Ẩn chi phí khi người gọi là lễ tân hoặc huấn luyện viên (BR-F11-15). */
    public MaintenanceLogDto maskCostIfNeeded(boolean canViewCost) {
        if (canViewCost || cost == null) {
            return this;
        }
        return new MaintenanceLogDto(id, equipmentId, equipmentName, equipmentCode, roomName, equipmentStatus,
            issue, status, reportedBy, reportedByName, reportedDate, scheduledDate, completedDate, null, createdAt);
    }
}
