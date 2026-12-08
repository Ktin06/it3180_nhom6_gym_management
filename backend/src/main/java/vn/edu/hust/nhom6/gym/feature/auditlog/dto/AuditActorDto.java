package vn.edu.hust.nhom6.gym.feature.auditlog.dto;

/**
 * Một người thao tác xuất hiện trong nhật ký hoạt động ({@code GET /api/v1/audit-logs/actors}), dùng cho ô lọc.
 */
public record AuditActorDto(
    Long userId,
    String name,
    String role
) {
}
