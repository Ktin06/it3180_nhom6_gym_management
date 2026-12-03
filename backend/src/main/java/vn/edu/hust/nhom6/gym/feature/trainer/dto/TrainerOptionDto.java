package vn.edu.hust.nhom6.gym.feature.trainer.dto;

/**
 * Huấn luyện viên đang hoạt động trả về từ {@code GET /api/v1/trainers} để hội viên chọn đặt buổi PT (M-03) hoặc
 * quản lý chọn huấn luyện viên cho lịch lớp (M-04).
 */
public record TrainerOptionDto(
        Long id,
        String staffCode,
        String fullName,
        String specialties,
        Long branchId) {
}
