package vn.edu.hust.nhom6.gym.feature.auditlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp {@link AuditLogService} trên PostgreSQL thật (Testcontainers).
 * Không gắn {@code @Transactional} lên lớp test để kiểm chứng rollback giao dịch thật.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class AuditLogServiceTest {

    @Autowired
    private AuditLogService auditLogService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate tx;

    @Autowired
    private JsonMapper jsonMapper;

    private Long userId;
    private Long branchId;

    @BeforeEach
    void chuanBiDuLieu() {
        DatabaseCleaner.truncate(jdbc, "audit_logs", "branches", "users");
        branchId = jdbc.queryForObject(
            "INSERT INTO branches (code, name, open_time, close_time) VALUES ('AUD01', 'Chi nhanh Audit', '06:00', '22:00') RETURNING id",
            Long.class);
        userId = jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES ('audit.manager@gym.vn', 'hash', 'BRANCH_MANAGER') RETURNING id",
            Long.class);
    }

    @AfterEach
    void donRequestContext() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("Ghi đúng toàn bộ cột audit_logs, lấy IP từ X-Forwarded-For và đọc lại được jsonb")
    void record_ghiDungCacCotVaDocLaiDuocJsonb() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.10, 10.0.0.1");
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        CurrentUser actor = new CurrentUser(userId, UserRole.BRANCH_MANAGER);

        auditLogService.record(
            actor,
            branchId,
            "RETIRE",
            "equipment",
            42L,
            Map.of("status", "ACTIVE"),
            Map.of("status", "RETIRED")
        );

        Map<String, Object> row = jdbc.queryForMap("""
            SELECT user_id, branch_id, action, entity, entity_id,
                   old_value::text AS old_value_text,
                   new_value::text AS new_value_text,
                   old_value->>'status' AS old_status,
                   new_value->>'status' AS new_status,
                   ip, created_at, updated_at
            FROM audit_logs""");

        assertThat(row.get("user_id")).isEqualTo(userId);
        assertThat(row.get("branch_id")).isEqualTo(branchId);
        assertThat(row.get("action")).isEqualTo("RETIRE");
        assertThat(row.get("entity")).isEqualTo("equipment");
        assertThat(row.get("entity_id")).isEqualTo(42L);
        assertThat(row.get("old_status")).isEqualTo("ACTIVE");
        assertThat(row.get("new_status")).isEqualTo("RETIRED");
        assertThat(row.get("ip")).isEqualTo("203.0.113.10");
        assertThat(row.get("created_at")).isNotNull();
        assertThat(row.get("updated_at")).isNotNull();

        JsonNode oldNode = jsonMapper.readTree((String) row.get("old_value_text"));
        JsonNode newNode = jsonMapper.readTree((String) row.get("new_value_text"));
        assertThat(oldNode.get("status").asString()).isEqualTo("ACTIVE");
        assertThat(newNode.get("status").asString()).isEqualTo("RETIRED");
    }

    @Test
    @DisplayName("Thao tác chính bị rollback thì dòng nhật ký cũng bị hủy trong cùng giao dịch")
    void record_thaoTacChinhRollbackThiKhongConDongNhatKy() {
        CurrentUser actor = new CurrentUser(userId, UserRole.BRANCH_MANAGER);

        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            jdbc.update("UPDATE branches SET name = 'Ten moi se bi rollback' WHERE id = ?", branchId);
            auditLogService.record(
                actor,
                branchId,
                "UPDATE",
                "branches",
                branchId,
                Map.of("name", "Chi nhanh Audit"),
                Map.of("name", "Ten moi se bi rollback")
            );
            throw new IllegalStateException("Giả lập lỗi nghiệp vụ để rollback");
        }))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("rollback");

        String branchName = jdbc.queryForObject("SELECT name FROM branches WHERE id = ?", String.class, branchId);
        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);

        assertThat(branchName).isEqualTo("Chi nhanh Audit");
        assertThat(auditCount).isZero();
    }

    @Test
    @DisplayName("Gọi từ tác vụ nền (recordSystem) thì user_id và ip đều rỗng")
    void recordSystem_tacVuNenThiUserIdVaIpRong() {
        // Kể cả khi còn RequestContext sót lại, recordSystem vẫn phải để user_id và ip là null.
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.7");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        auditLogService.recordSystem(
            branchId,
            "EXPIRE",
            "memberships",
            99L,
            Map.of("status", "ACTIVE"),
            Map.of("status", "EXPIRED")
        );

        Map<String, Object> row = jdbc.queryForMap("""
            SELECT user_id, branch_id, action, entity, entity_id,
                   old_value->>'status' AS old_status,
                   new_value->>'status' AS new_status,
                   ip
            FROM audit_logs""");

        assertThat(row.get("user_id")).isNull();
        assertThat(row.get("ip")).isNull();
        assertThat(row.get("branch_id")).isEqualTo(branchId);
        assertThat(row.get("action")).isEqualTo("EXPIRE");
        assertThat(row.get("entity")).isEqualTo("memberships");
        assertThat(row.get("entity_id")).isEqualTo(99L);
        assertThat(row.get("old_status")).isEqualTo("ACTIVE");
        assertThat(row.get("new_status")).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("Cho phép old_value/new_value/branch_id/entity_id rỗng và fallback sang remoteAddr khi không có X-Forwarded-For")
    void record_choPhepGiaTriNullVaFallbackRemoteAddr() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.168.1.50");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        CurrentUser actor = new CurrentUser(userId, UserRole.SUPER_ADMIN);
        auditLogService.record(
            actor,
            null,
            "CREATE",
            "system_configs",
            null,
            null,
            Map.of("configKey", "FREEZE_MAX_TIMES", "configValue", "2")
        );

        Map<String, Object> row = jdbc.queryForMap("""
            SELECT user_id, branch_id, action, entity, entity_id,
                   old_value, new_value->>'configKey' AS config_key, ip
            FROM audit_logs""");

        assertThat(row.get("user_id")).isEqualTo(userId);
        assertThat(row.get("branch_id")).isNull();
        assertThat(row.get("entity_id")).isNull();
        assertThat(row.get("old_value")).isNull();
        assertThat(row.get("config_key")).isEqualTo("FREEZE_MAX_TIMES");
        assertThat(row.get("ip")).isEqualTo("192.168.1.50");
    }

    @Test
    @DisplayName("Ghi tường minh userId/ip và tự cắt IP quá 45 ký tự để không làm lỗi giao dịch")
    void record_tuongMinhUserIdVaCatIpQua45KyTu() {
        String overlongIp = "  " + "a".repeat(60) + "  ";

        auditLogService.record(
            userId,
            branchId,
            "UPDATE",
            "equipment",
            15L,
            Map.of("condition", "GOOD"),
            Map.of("condition", "BROKEN"),
            overlongIp
        );

        String storedIp = jdbc.queryForObject("SELECT ip FROM audit_logs", String.class);
        assertThat(storedIp).hasSize(45).isEqualTo("a".repeat(45));
    }

    @Test
    @DisplayName("Bắt buộc action và entity không rỗng và không vượt quá 50 ký tự")
    void record_kiemTraThamSoBatBuoc() {
        assertThatThrownBy(() -> auditLogService.recordSystem(branchId, "   ", "equipment", 1L, null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("action");

        assertThatThrownBy(() -> auditLogService.recordSystem(branchId, "UPDATE", null, 1L, null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("entity");

        assertThatThrownBy(() -> auditLogService.recordSystem(branchId, "A".repeat(51), "equipment", 1L, null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("50");
    }
}
