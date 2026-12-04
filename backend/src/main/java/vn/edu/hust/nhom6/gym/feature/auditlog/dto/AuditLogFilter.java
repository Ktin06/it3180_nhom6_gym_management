package vn.edu.hust.nhom6.gym.feature.auditlog.dto;

import java.time.LocalDate;

/**
 * Tham số lọc danh sách nhật ký hoạt động ({@code GET /api/v1/audit-logs}).
 */
public record AuditLogFilter(
    LocalDate fromDate,
    LocalDate toDate,
    Long userId,
    Long branchId,
    String entity,
    String action,
    int page,
    int size
) {
}
