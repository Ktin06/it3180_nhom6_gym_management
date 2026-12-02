package vn.edu.hust.nhom6.gym.feature.auditlog.repository;

import java.sql.Types;
import java.time.OffsetDateTime;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

/**
 * Ghi dòng vào bảng {@code audit_logs} (V1_04) trong cùng giao dịch với thao tác nghiệp vụ.
 */
@Repository
@RequiredArgsConstructor
public class AuditLogRepository {

    private static final String INSERT_SQL = """
        INSERT INTO audit_logs (
            user_id, branch_id, action, entity, entity_id,
            old_value, new_value, ip, created_at, updated_at
        )
        VALUES (
            :userId, :branchId, :action, :entity, :entityId,
            CAST(:oldValue AS jsonb), CAST(:newValue AS jsonb), :ip, :at, :at
        )""";

    private final EntityManager entities;
    private final NamedParameterJdbcTemplate jdbc;

    public void insert(Long userId, Long branchId, String action, String entity, Long entityId,
            String oldValueJson, String newValueJson, String ip, OffsetDateTime at) {
        // Đẩy các thay đổi JPA đang chờ xuống CSDL trước khi INSERT qua JDBC để không vướng khóa ngoại
        // (user_id, branch_id) nếu dòng cha vừa được tạo trong cùng giao dịch.
        entities.flush();
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("userId", userId, Types.BIGINT)
            .addValue("branchId", branchId, Types.BIGINT)
            .addValue("action", action, Types.VARCHAR)
            .addValue("entity", entity, Types.VARCHAR)
            .addValue("entityId", entityId, Types.BIGINT)
            .addValue("oldValue", oldValueJson, Types.VARCHAR)
            .addValue("newValue", newValueJson, Types.VARCHAR)
            .addValue("ip", ip, Types.VARCHAR)
            .addValue("at", at, Types.TIMESTAMP_WITH_TIMEZONE);
        jdbc.update(INSERT_SQL, params);
    }
}
