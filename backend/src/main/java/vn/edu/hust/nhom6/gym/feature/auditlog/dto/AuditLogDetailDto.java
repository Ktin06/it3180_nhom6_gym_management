package vn.edu.hust.nhom6.gym.feature.auditlog.dto;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * Chi tiết một dòng nhật ký hoạt động ({@code GET /api/v1/audit-logs/{id}}), gồm giá trị cũ, giá trị mới và IP.
 */
public record AuditLogDetailDto(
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
    Map<String, Object> oldValue,
    Map<String, Object> newValue,
    String ip
) {
}
