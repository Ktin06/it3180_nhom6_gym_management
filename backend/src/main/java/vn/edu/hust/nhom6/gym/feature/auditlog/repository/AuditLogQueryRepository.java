package vn.edu.hust.nhom6.gym.feature.auditlog.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditActorDto;

/**
 * Truy vấn chỉ đọc bảng {@code audit_logs} phục vụ xem, lọc, danh sách người thao tác và chi tiết (research R8, R9).
 * Chỉ đọc {@code users}, {@code staff}, {@code members}, {@code branches} trong gói mình, không thêm hàm vào
 * repository của chức năng khác.
 */
@Repository
@RequiredArgsConstructor
public class AuditLogQueryRepository {

    private static final String BASE_JOINS = """
        FROM audit_logs a
        LEFT JOIN users u ON u.id = a.user_id
        LEFT JOIN staff s ON s.user_id = a.user_id
        LEFT JOIN members m ON m.user_id = a.user_id
        LEFT JOIN branches b ON b.id = a.branch_id
        """;

    private static final String FILTER_WHERE = """
        WHERE a.created_at >= :from
          AND a.created_at < :toExclusive
          AND (CAST(:userId AS bigint) IS NULL OR a.user_id = :userId)
          AND (CAST(:branchId AS bigint) IS NULL OR a.branch_id = :branchId)
          AND (CAST(:entity AS varchar) IS NULL OR a.entity = :entity)
          AND (CAST(:action AS varchar) IS NULL OR a.action = :action)
        """;

    private static final String SELECT_COLUMNS = """
        SELECT a.id,
               a.created_at,
               a.user_id,
               COALESCE(s.full_name, m.full_name, u.email) AS actor_name,
               u.role AS actor_role,
               a.branch_id,
               b.name AS branch_name,
               a.action,
               a.entity,
               a.entity_id,
               a.old_value::text AS old_value_json,
               a.new_value::text AS new_value_json,
               a.ip
        """;

    private final NamedParameterJdbcTemplate jdbc;

    public List<AuditLogRow> findPage(OffsetDateTime from, OffsetDateTime toExclusive, Long userId, Long branchId,
            String entity, String action, int limit, int offset) {
        MapSqlParameterSource params = filterParams(from, toExclusive, userId, branchId, entity, action)
            .addValue("limit", limit, Types.INTEGER)
            .addValue("offset", offset, Types.INTEGER);

        String sql = SELECT_COLUMNS + BASE_JOINS + FILTER_WHERE
            + "ORDER BY a.created_at DESC, a.id DESC LIMIT :limit OFFSET :offset";
        return jdbc.query(sql, params, (rs, rowNum) -> mapRow(rs));
    }

    public long count(OffsetDateTime from, OffsetDateTime toExclusive, Long userId, Long branchId,
            String entity, String action) {
        MapSqlParameterSource params = filterParams(from, toExclusive, userId, branchId, entity, action);
        String sql = "SELECT COUNT(*) FROM audit_logs a " + FILTER_WHERE;
        Long total = jdbc.queryForObject(sql, params, Long.class);
        return total == null ? 0L : total;
    }

    public Optional<AuditLogRow> findDetailById(Long id, Long requiredBranchId) {
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("id", id, Types.BIGINT)
            .addValue("branchId", requiredBranchId, Types.BIGINT);

        String sql = SELECT_COLUMNS + BASE_JOINS
            + "WHERE a.id = :id AND (CAST(:branchId AS bigint) IS NULL OR a.branch_id = :branchId)";
        List<AuditLogRow> rows = jdbc.query(sql, params, (rs, rowNum) -> mapRow(rs));
        return rows.stream().findFirst();
    }

    public List<AuditActorDto> findActors(OffsetDateTime from, OffsetDateTime toExclusive, Long branchId) {
        MapSqlParameterSource params = new MapSqlParameterSource()
            .addValue("from", from, Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("toExclusive", toExclusive, Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("branchId", branchId, Types.BIGINT);

        String sql = """
            SELECT DISTINCT
                   a.user_id,
                   COALESCE(s.full_name, m.full_name, u.email) AS actor_name,
                   u.role AS actor_role
            FROM audit_logs a
            JOIN users u ON u.id = a.user_id
            LEFT JOIN staff s ON s.user_id = a.user_id
            LEFT JOIN members m ON m.user_id = a.user_id
            WHERE a.user_id IS NOT NULL
              AND a.created_at >= :from
              AND a.created_at < :toExclusive
              AND (CAST(:branchId AS bigint) IS NULL OR a.branch_id = :branchId)
            ORDER BY actor_name ASC, a.user_id ASC""";

        return jdbc.query(sql, params, (rs, rowNum) -> new AuditActorDto(
            rs.getObject("user_id", Long.class),
            rs.getString("actor_name"),
            rs.getString("actor_role")
        ));
    }

    private static MapSqlParameterSource filterParams(OffsetDateTime from, OffsetDateTime toExclusive,
            Long userId, Long branchId, String entity, String action) {
        return new MapSqlParameterSource()
            .addValue("from", from, Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("toExclusive", toExclusive, Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("userId", userId, Types.BIGINT)
            .addValue("branchId", branchId, Types.BIGINT)
            .addValue("entity", entity, Types.VARCHAR)
            .addValue("action", action, Types.VARCHAR);
    }

    private static AuditLogRow mapRow(ResultSet rs) throws SQLException {
        OffsetDateTime createdAt = rs.getObject("created_at", OffsetDateTime.class);
        OffsetDateTime createdAtUtc = createdAt == null ? null : createdAt.withOffsetSameInstant(ZoneOffset.UTC);
        return new AuditLogRow(
            rs.getObject("id", Long.class),
            createdAtUtc,
            rs.getObject("user_id", Long.class),
            rs.getString("actor_name"),
            rs.getString("actor_role"),
            rs.getObject("branch_id", Long.class),
            rs.getString("branch_name"),
            rs.getString("action"),
            rs.getString("entity"),
            rs.getObject("entity_id", Long.class),
            rs.getString("old_value_json"),
            rs.getString("new_value_json"),
            rs.getString("ip")
        );
    }

    public record AuditLogRow(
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
        String oldValueJson,
        String newValueJson,
        String ip
    ) {
    }
}
