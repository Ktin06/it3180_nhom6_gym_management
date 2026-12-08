package vn.edu.hust.nhom6.gym.feature.auditlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;

/**
 * Kiểm thử tích hợp {@link AuditLogService} trên PostgreSQL thật (Testcontainers).
 * Không gắn {@code @Transactional} lên lớp test để kiểm chứng {@code Propagation.MANDATORY} và rollback thật.
 */
@Import(TestcontainersConfiguration.class)
// A distinct context owns a separate PostgreSQL container: these tests commit destructive cleanup.
@SpringBootTest(properties = "gym.test.context=audit-log-service")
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
        DatabaseCleaner.truncate(jdbc, "audit_logs", "users");
        branchId = jdbc.queryForObject("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('AUD01', 'Chi nhanh Audit', '06:00', '22:00', 'ACTIVE')
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name, status = 'ACTIVE'
            RETURNING id""",
            Long.class);
        userId = jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES ('audit.manager@gym.vn', 'hash', 'BRANCH_MANAGER') RETURNING id",
            Long.class);
    }

    @AfterEach
    void donNguCanh() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
        DatabaseCleaner.truncate(jdbc, "audit_logs", "users");
        jdbc.update("DELETE FROM branches WHERE code = 'AUD01'");
    }

    @Test
    @DisplayName("TC-F17.1.1-01a: Ghi đủ cột; X-Forwarded-For lấy IP đầu tiên và đọc lại được jsonb")
    void ghiDuCotVaLayIpTuXForwardedFor() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "203.0.113.5, 10.0.0.1");
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        tx.executeWithoutResult(status -> auditLogService.record(
            "RETIRE",
            "equipment",
            42L,
            branchId,
            Map.of("status", "ACTIVE"),
            Map.of("status", "RETIRED")
        ));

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
        assertThat(row.get("ip")).isEqualTo("203.0.113.5");
        assertThat(row.get("created_at")).isNotNull();
        assertThat(row.get("updated_at")).isNotNull();

        JsonNode oldNode = jsonMapper.readTree((String) row.get("old_value_text"));
        JsonNode newNode = jsonMapper.readTree((String) row.get("new_value_text"));
        assertThat(oldNode.get("status").asString()).isEqualTo("ACTIVE");
        assertThat(newNode.get("status").asString()).isEqualTo("RETIRED");
    }

    @Test
    @DisplayName("TC-F17.1.1-02a: Thao tác lỗi 422 sau khi ghi thì giao dịch rollback và không còn dòng nhật ký")
    void thaoTacLoi422SauKhiGhiThiRollbackKhongConDong() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");

        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            jdbc.update("UPDATE branches SET name = 'Ten moi se bi rollback' WHERE id = ?", branchId);
            auditLogService.record(
                AuditLogService.UPDATE,
                "branches",
                branchId,
                branchId,
                Map.of("name", "Chi nhanh Audit"),
                Map.of("name", "Ten moi se bi rollback")
            );
            throw new BusinessRuleException("Lỗi nghiệp vụ 422 sau khi ghi nhật ký.");
        }))
            .isInstanceOf(BusinessRuleException.class);

        String branchName = jdbc.queryForObject("SELECT name FROM branches WHERE id = ?", String.class, branchId);
        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);

        assertThat(branchName).isEqualTo("Chi nhanh Audit");
        assertThat(auditCount).isZero();
    }

    @Test
    @DisplayName("TC-F17.1.1-02b: Dòng vừa ghi đọc được ngay bằng JDBC trong cùng giao dịch")
    void dongVuaGhiDocDuocBangJdbcTrongCungGiaoDich() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");

        tx.executeWithoutResult(status -> {
            auditLogService.record(
                "CLASS_BOOKING_LOCK",
                "members",
                100L,
                branchId,
                null,
                Map.of("lockedUntil", "2026-12-10T00:00:00Z")
            );

            Integer countInSameTx = jdbc.queryForObject("""
                SELECT COUNT(*) FROM audit_logs
                WHERE entity = 'members' AND entity_id = 100 AND action = 'CLASS_BOOKING_LOCK'""",
                Integer.class);
            assertThat(countInSameTx).isEqualTo(1);
        });
    }

    @Test
    @DisplayName("TC-F17.1.1-03a: Thiếu action thì báo lỗi và thao tác chính bị hủy")
    void thieuActionThiBaoLoiVaHuyThaoTacChinh() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");

        assertThatThrownBy(() -> tx.executeWithoutResult(status -> {
            jdbc.update("UPDATE branches SET name = 'Ten moi phai bi huy' WHERE id = ?", branchId);
            auditLogService.record(
                "   ",
                "branches",
                branchId,
                branchId,
                Map.of("name", "Chi nhanh Audit"),
                Map.of("name", "Ten moi phai bi huy")
            );
        }))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("action");

        String branchName = jdbc.queryForObject("SELECT name FROM branches WHERE id = ?", String.class, branchId);
        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);

        assertThat(branchName).isEqualTo("Chi nhanh Audit");
        assertThat(auditCount).isZero();
    }

    @Test
    @DisplayName("TC-F17.1.1-04a: Không đăng nhập (tác vụ nền) thì user_id và ip rỗng")
    void khongDangNhapThiUserIdVaIpRong() {
        // Spring Boot Mock WebEnvironment tự gắn MockHttpServletRequest trước mỗi test; xóa đi để mô phỏng đúng
        // luồng tác vụ nền 00:00 (không có SecurityContext và không có HTTP request).
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();

        tx.executeWithoutResult(status -> auditLogService.record(
            AuditLogService.UPDATE,
            "memberships",
            99L,
            branchId,
            Map.of("status", "ACTIVE"),
            Map.of("status", "EXPIRED")
        ));

        Map<String, Object> row = jdbc.queryForMap("""
            SELECT user_id, branch_id, action, entity, entity_id,
                   old_value->>'status' AS old_status,
                   new_value->>'status' AS new_status,
                   ip
            FROM audit_logs""");

        assertThat(row.get("user_id")).isNull();
        assertThat(row.get("ip")).isNull();
        assertThat(row.get("branch_id")).isEqualTo(branchId);
        assertThat(row.get("action")).isEqualTo(AuditLogService.UPDATE);
        assertThat(row.get("entity")).isEqualTo("memberships");
        assertThat(row.get("entity_id")).isEqualTo(99L);
        assertThat(row.get("old_status")).isEqualTo("ACTIVE");
        assertThat(row.get("new_status")).isEqualTo("EXPIRED");
    }

    @Test
    @DisplayName("TC-F17.1.1-05a: Bỏ các khóa nhạy cảm đệ quy không phân biệt hoa thường; Map rỗng sau lọc lưu null")
    void boKhoaNhayCamDeQuyVaMapRongSauLocLuuNull() {
        setAuthenticatedUser(userId, "SUPER_ADMIN");

        Map<String, Object> oldOnlySensitive = Map.of(
            "password", "old-secret",
            "PasswordHash", "$2a$old",
            "REFRESHTOKEN", "rt-old"
        );
        Map<String, Object> newWithNestedSensitive = Map.of(
            "email", "member@gym.vn",
            "password", "new-secret",
            "token", "jwt-abc",
            "resetToken", "reset-123",
            "nested", Map.of(
                "role", "MEMBER",
                "PASSWORD", "nested-secret",
                "Token", "nested-token"
            ),
            "sessions", List.of(
                Map.of("device", "web", "refreshToken", "rt-session-1")
            )
        );

        tx.executeWithoutResult(status -> auditLogService.record(
            AuditLogService.UPDATE,
            "users",
            userId,
            null,
            oldOnlySensitive,
            newWithNestedSensitive
        ));

        Map<String, Object> row = jdbc.queryForMap(
            "SELECT old_value, new_value::text AS new_value_text FROM audit_logs");

        assertThat(row.get("old_value")).isNull();

        String newValueText = (String) row.get("new_value_text");
        JsonNode newNode = jsonMapper.readTree(newValueText);
        assertThat(newNode.get("email").asString()).isEqualTo("member@gym.vn");
        assertThat(newNode.has("password")).isFalse();
        assertThat(newNode.has("token")).isFalse();
        assertThat(newNode.has("resetToken")).isFalse();
        assertThat(newNode.get("nested").get("role").asString()).isEqualTo("MEMBER");
        assertThat(newNode.get("nested").has("PASSWORD")).isFalse();
        assertThat(newNode.get("nested").has("Token")).isFalse();
        assertThat(newNode.get("sessions").get(0).get("device").asString()).isEqualTo("web");
        assertThat(newNode.get("sessions").get(0).has("refreshToken")).isFalse();
    }

    @Test
    @DisplayName("TC-F17.1.1-06a: Gọi ngoài giao dịch thì báo lỗi IllegalTransactionStateException và không ghi dòng nào")
    void goiNgoaiGiaoDichThiBaoLoiVaKhongCoDong() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");

        assertThatThrownBy(() -> auditLogService.record(
            AuditLogService.CREATE,
            "equipment",
            10L,
            branchId,
            null,
            Map.of("status", "ACTIVE")
        ))
            .isInstanceOf(IllegalTransactionStateException.class);

        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);
        assertThat(auditCount).isZero();
    }

    @Test
    @DisplayName("TC-F17.1.1-07a: Không có header X-Forwarded-For thì dùng getRemoteAddr và cắt tối đa 45 ký tự")
    void khongCoHeaderThiDungRemoteAddrVaCatToiDa45KyTu() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.168.1.50");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        tx.executeWithoutResult(status -> auditLogService.record(
            AuditLogService.CREATE,
            "equipment",
            15L,
            branchId,
            null,
            Map.of("name", "May chay bo")
        ));

        String storedIp = jdbc.queryForObject("SELECT ip FROM audit_logs WHERE entity_id = 15", String.class);
        assertThat(storedIp).isEqualTo("192.168.1.50");

        // Kiểm tra thêm trường hợp X-Forwarded-For vượt 45 ký tự vẫn cắt an toàn không làm lỗi giao dịch.
        MockHttpServletRequest longIpRequest = new MockHttpServletRequest();
        longIpRequest.addHeader("X-Forwarded-For", "  " + "a".repeat(60) + ", 10.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(longIpRequest));

        tx.executeWithoutResult(status -> auditLogService.record(
            AuditLogService.DEACTIVATE,
            "equipment",
            16L,
            branchId,
            Map.of("status", "ACTIVE"),
            Map.of("status", "INACTIVE")
        ));

        String truncatedIp = jdbc.queryForObject("SELECT ip FROM audit_logs WHERE entity_id = 16", String.class);
        assertThat(truncatedIp).hasSize(45).isEqualTo("a".repeat(45));
    }

    @Test
    @DisplayName("TC-F17.1.1-08a: oldValue bằng newValue thì không ghi dòng nhật ký nào")
    void cuBangMoiThiKhongGhi() {
        setAuthenticatedUser(userId, "BRANCH_MANAGER");

        tx.executeWithoutResult(status -> auditLogService.record(
            AuditLogService.UPDATE,
            "packages",
            25L,
            branchId,
            Map.of("name", "Goi 1 thang", "price", 500000),
            Map.of("name", "Goi 1 thang", "price", 500000)
        ));

        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);
        assertThat(auditCount).isZero();
    }

    private static void setAuthenticatedUser(Long userId, String role) {
        var auth = new UsernamePasswordAuthenticationToken(
            String.valueOf(userId),
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
