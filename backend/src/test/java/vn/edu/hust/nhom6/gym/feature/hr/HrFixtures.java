package vn.edu.hust.nhom6.gym.feature.hr;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/**
 * Dữ liệu dựng bằng SQL cho kiểm thử F13 (ca làm, chấm công, lương/hoa hồng).
 */
public final class HrFixtures {

    public record StaffAccount(Long userId, Long staffId) {}

    private final JdbcTemplate jdbc;
    private final JwtTokenService tokens;
    public Long cn01;
    public Long cn02;

    public HrFixtures(JdbcTemplate jdbc, JwtTokenService tokens) {
        this.jdbc = jdbc;
        this.tokens = tokens;
    }

    public void reset() {
        DatabaseCleaner.truncate(
                jdbc, "users", "staff", "shifts", "attendances", "payrolls", "pt_sessions",
                "members", "packages", "memberships", "audit_logs");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("""
                INSERT INTO branches (code, name, open_time, close_time)
                VALUES ('CN02', 'Chi nhánh 2', '06:00', '22:00')
                ON CONFLICT (code) DO NOTHING""");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN02'", Long.class);
    }

    public Long owner(String email) {
        return jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', 'SUPER_ADMIN') RETURNING id",
                Long.class,
                email);
    }

    public Long memberUser(String email) {
        return jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', 'MEMBER') RETURNING id",
                Long.class,
                email);
    }

    public StaffAccount staff(
            String email,
            UserRole role,
            Long branchId,
            String staffCode,
            String fullName,
            String phone,
            int baseSalary,
            BigDecimal commissionRate,
            String status) {
        Long userId = jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
                Long.class,
                email,
                role.name());
        Long staffId = jdbc.queryForObject("""
                INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone, base_salary, commission_rate, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id""",
                Long.class,
                userId,
                branchId,
                staffCode,
                fullName,
                phone,
                baseSalary,
                commissionRate,
                status);
        return new StaffAccount(userId, staffId);
    }

    public Long shift(Long staffId, Long branchId, OffsetDateTime startAt, OffsetDateTime endAt, Long createdBy) {
        return jdbc.queryForObject("""
                INSERT INTO shifts (staff_id, branch_id, start_at, end_at, created_by)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id""",
                Long.class,
                staffId,
                branchId,
                startAt,
                endAt,
                createdBy);
    }

    public long count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    public RequestPostProcessor bearer(Long userId, UserRole role) {
        String token = tokens.generateAccessToken(userId, "u" + userId + "@example.com", role);
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }
}
