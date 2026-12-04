package vn.edu.hust.nhom6.gym.feature.gamification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/**
 * Dữ liệu dựng bằng SQL cho các kiểm thử tích hợp F19 Gamification.
 *
 * <p>Giữ nguyên tính độc lập giữa các lớp kiểm thử trong cùng container PostgreSQL: {@link #reset()} dọn sạch
 * dữ liệu nghiệp vụ và khôi phục đúng 7 huy hiệu {@code ACTIVE} chuẩn của migration {@code V9_08}.
 */
final class GamificationFixtures {
    private final JdbcTemplate jdbc;
    private final JwtTokenService tokens;
    Long cn01;
    Long cn02;
    Long receptionistCn01;
    Long managerCn01;
    Long trainerCn01;
    Long superAdmin;
    private int seq;

    record MemberAccount(Long userId, Long memberId, String code, String phone, String email, String fullName) { }

    GamificationFixtures(JdbcTemplate jdbc, JwtTokenService tokens) {
        this.jdbc = jdbc;
        this.tokens = tokens;
    }

    void reset() {
        DatabaseCleaner.truncate(jdbc,
            "users", "staff", "members", "packages", "memberships", "invoices", "invoice_items",
            "checkins", "member_badges", "notifications", "membership_freezes");
        restoreDefaultBadges();
        jdbc.update("UPDATE branches SET status = 'ACTIVE', open_time = '06:00', close_time = '22:00' WHERE code = 'CN01'");
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('CN02', 'Chi nhánh 2', '06:00', '22:00', 'ACTIVE')
            ON CONFLICT (code) DO UPDATE SET status = 'ACTIVE', open_time = '06:00', close_time = '22:00'""");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN02'", Long.class);
        seq = 0;

        superAdmin = staff("admin-f19@example.com", UserRole.SUPER_ADMIN, null);
        managerCn01 = staff("manager-f19@example.com", UserRole.BRANCH_MANAGER, cn01);
        receptionistCn01 = staff("reception-f19@example.com", UserRole.RECEPTIONIST, cn01);
        trainerCn01 = staff("trainer-f19@example.com", UserRole.TRAINER, cn01);
    }

    /** Khôi phục bảng {@code badges} về đúng 7 huy hiệu {@code ACTIVE} nạp sẵn từ {@code V9_08}. */
    void restoreDefaultBadges() {
        jdbc.update("DELETE FROM member_badges");
        jdbc.update("""
            DELETE FROM badges WHERE code NOT IN (
                'BADGE_CHECKIN_FIRST', 'BADGE_DAYS_010', 'BADGE_DAYS_050', 'BADGE_DAYS_100',
                'BADGE_STREAK_07', 'BADGE_STREAK_30', 'BADGE_STREAK_90'
            )""");
        jdbc.update("""
            INSERT INTO badges (code, name, description, icon_url, rule, status) VALUES
                ('BADGE_CHECKIN_FIRST', 'Lần đầu đi tập', 'Có ngày tập đầu tiên',
                    'rocket', '{"type":"CHECKIN_COUNT","count":1}'::jsonb, 'ACTIVE'),
                ('BADGE_DAYS_010', '10 ngày tập', 'Tổng cộng 10 ngày có tập',
                    'star', '{"type":"CHECKIN_COUNT","count":10}'::jsonb, 'ACTIVE'),
                ('BADGE_DAYS_050', '50 ngày tập', 'Tổng cộng 50 ngày có tập',
                    'trophy', '{"type":"CHECKIN_COUNT","count":50}'::jsonb, 'ACTIVE'),
                ('BADGE_DAYS_100', '100 ngày tập', 'Tổng cộng 100 ngày có tập',
                    'crown', '{"type":"CHECKIN_COUNT","count":100}'::jsonb, 'ACTIVE'),
                ('BADGE_STREAK_07', 'Chuỗi 7 ngày tập', 'Có 7 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập',
                    'fire', '{"type":"STREAK","days":7}'::jsonb, 'ACTIVE'),
                ('BADGE_STREAK_30', 'Chuỗi 30 ngày tập', 'Có 30 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập',
                    'thunderbolt', '{"type":"STREAK","days":30}'::jsonb, 'ACTIVE'),
                ('BADGE_STREAK_90', 'Chuỗi 90 ngày tập', 'Có 90 ngày tập liên tiếp, nghỉ tối đa 1 ngày giữa hai ngày tập',
                    'heart', '{"type":"STREAK","days":90}'::jsonb, 'ACTIVE')
            ON CONFLICT (code) DO UPDATE SET
                name = EXCLUDED.name,
                description = EXCLUDED.description,
                icon_url = EXCLUDED.icon_url,
                rule = EXCLUDED.rule,
                status = 'ACTIVE',
                updated_at = now()""");
    }

    Long staff(String email, UserRole role, Long branchId) {
        Long userId = jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
            Long.class, email, role.name());
        if (branchId != null) {
            jdbc.update("INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?)",
                userId, branchId, "NVF" + userId, "Nhân viên " + role.name());
        }
        return userId;
    }

    MemberAccount member(Long homeBranchId, String fullName, boolean withUser) {
        int n = ++seq;
        String email = withUser ? "hv-f19-" + n + "@example.com" : null;
        Long userId = null;
        if (withUser) {
            userId = jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', 'MEMBER') RETURNING id",
                Long.class, email);
        }
        String code = String.format("HV9%05d", n);
        String phone = String.format("0919%06d", n);
        Long memberId = jdbc.queryForObject("""
            INSERT INTO members (user_id, home_branch_id, member_code, full_name, phone, status)
            VALUES (?, ?, ?, ?, ?, 'ACTIVE') RETURNING id""", Long.class,
            userId, homeBranchId, code, fullName, phone);
        return new MemberAccount(userId, memberId, code, phone, email, fullName);
    }

    MemberAccount memberWithStatus(Long homeBranchId, String fullName, String status, boolean softDeleted) {
        int n = ++seq;
        String code = String.format("HV9%05d", n);
        String phone = String.format("0919%06d", n);
        Long memberId = jdbc.queryForObject("""
            INSERT INTO members (user_id, home_branch_id, member_code, full_name, phone, status, deleted_at)
            VALUES (NULL, ?, ?, ?, ?, ?, ?) RETURNING id""", Long.class,
            homeBranchId, code, fullName, phone, status, softDeleted ? OffsetDateTime.now(ZoneOffset.UTC) : null);
        return new MemberAccount(null, memberId, code, phone, null, fullName);
    }

    /** Tạo gói TIME toàn chuỗi đang hoạt động (dùng được ở cả CN01 và CN02). */
    Long timeMembership(Long memberId) {
        int n = ++seq;
        Long pkgId = jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
            VALUES (NULL, ?, ?, 'TIME', 365, NULL, 1000000, 'ACTIVE') RETURNING id""", Long.class,
            "F19_TIME_" + n, "Gói F19 " + n);
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id,
                                     start_date, end_date, total_sessions, remaining_sessions, status)
            VALUES (?, ?, 'TIME', NULL, ?, '2026-01-01', '2027-12-31', NULL, NULL, 'ACTIVE') RETURNING id""",
            Long.class, memberId, pkgId, cn01);
    }

    Long insertCheckin(Long memberId, Long membershipId, Long branchId, LocalDate checkinDate,
            OffsetDateTime checkedInAt) {
        return jdbc.queryForObject("""
            INSERT INTO checkins (member_id, membership_id, branch_id, created_by, method,
                                  checkin_date, session_deducted, checked_in_at)
            VALUES (?, ?, ?, ?, 'MANUAL', ?, false, ?) RETURNING id""", Long.class,
            memberId, membershipId, branchId, receptionistCn01, checkinDate, checkedInAt);
    }

    Long insertCheckinDay(Long memberId, Long membershipId, Long branchId, LocalDate vnDate) {
        return insertCheckin(memberId, membershipId, branchId, vnDate, vnUtc(vnDate, LocalTime.of(9, 0)));
    }

    void insertMemberBadge(Long memberId, String badgeCode, OffsetDateTime earnedAt) {
        Long badgeId = badgeId(badgeCode);
        jdbc.update("""
            INSERT INTO member_badges (member_id, badge_id, earned_at)
            VALUES (?, ?, ?) ON CONFLICT (member_id, badge_id) DO NOTHING""",
            memberId, badgeId, earnedAt);
    }

    Long badgeId(String code) {
        return jdbc.queryForObject("SELECT id FROM badges WHERE code = ?", Long.class, code);
    }

    List<String> earnedBadgeCodes(Long memberId) {
        return jdbc.queryForList("""
            SELECT b.code FROM member_badges mb
            JOIN badges b ON b.id = mb.badge_id
            WHERE mb.member_id = ?
            ORDER BY mb.earned_at ASC, mb.id ASC""", String.class, memberId);
    }

    OffsetDateTime earnedAt(Long memberId, String badgeCode) {
        return jdbc.queryForObject("""
            SELECT mb.earned_at FROM member_badges mb
            JOIN badges b ON b.id = mb.badge_id
            WHERE mb.member_id = ? AND b.code = ?""", OffsetDateTime.class, memberId, badgeCode);
    }

    long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    RequestPostProcessor bearer(Long userId, UserRole role) {
        String token = tokens.generateAccessToken(userId, "u" + userId + "@example.com", role);
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }

    static OffsetDateTime vnUtc(LocalDate date, LocalTime time) {
        return date.atTime(time).atZone(VnTime.ZONE).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
    }

    static OffsetDateTime vnUtc(LocalDateTime dateTime) {
        return dateTime.atZone(VnTime.ZONE).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
    }
}
