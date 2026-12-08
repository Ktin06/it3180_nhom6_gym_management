package vn.edu.hust.nhom6.gym.feature.auditlog.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Một dòng tóm tắt trong danh sách nhật ký hoạt động ({@code GET /api/v1/audit-logs}).
 *
 * @param changedFields các khóa có giá trị khác nhau giữa {@code old_value} và {@code new_value}
 */
public record AuditLogSummaryDto(
    Long id,
    OffsetDateTime createdAt,
    Long userId,
    String actorName,
    String actorRole,
    Long branchId,
    String branchName,
    String action,
    String entity,
    Long entityId,
    List<String> changedFields
) {
}
