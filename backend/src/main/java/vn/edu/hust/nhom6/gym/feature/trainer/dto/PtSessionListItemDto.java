package vn.edu.hust.nhom6.gym.feature.trainer.dto;

import java.time.OffsetDateTime;

import vn.edu.hust.nhom6.gym.feature.trainer.entity.PtSessionStatus;

/**
 * Một buổi PT trong danh sách trả về cho hội viên (M-03), nhân viên tra cứu buổi PT của hội viên (M-06), hoặc quản lý
 * chi nhánh xem các buổi PT quá hạn chưa xác nhận (M-06, BR-F9.19). Thời điểm đều UTC.
 */
public record PtSessionListItemDto(
        Long id,
        Long trainerId,
        String trainerCode,
        String trainerName,
        Long memberId,
        String memberCode,
        String memberName,
        Long membershipId,
        Long branchId,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        PtSessionStatus status,
        OffsetDateTime confirmedAt,
        OffsetDateTime cancelledAt,
        String note) {
}
