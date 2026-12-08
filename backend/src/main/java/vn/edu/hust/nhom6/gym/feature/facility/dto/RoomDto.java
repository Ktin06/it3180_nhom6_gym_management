package vn.edu.hust.nhom6.gym.feature.facility.dto;

/**
 * Thông tin một phòng trả về từ {@code GET /api/v1/rooms} (F11, UC-F11.6, data-model.md mục 1, contracts/api.md mục 1).
 */
public record RoomDto(
        Long id,
        Long branchId,
        String name,
        String type,
        Integer capacity,
        String status) {
}
