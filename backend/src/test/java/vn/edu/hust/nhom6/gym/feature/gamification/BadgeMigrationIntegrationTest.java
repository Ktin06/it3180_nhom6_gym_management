package vn.edu.hust.nhom6.gym.feature.gamification;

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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/**
 * Kiểm thử tích hợp migration {@code V9_08__badges_status_va_danh_muc.sql} (T006, data-model.md mục 4).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BadgeMigrationIntegrationTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    GamificationFixtures f;

    @BeforeEach
    void setUp() {
        f = new GamificationFixtures(jdbc, tokens);
        f.restoreDefaultBadges();
    }

    @AfterEach
    void tearDown() {
        f.restoreDefaultBadges();
    }

    @Test
    @DisplayName("Migration nạp đủ đúng 7 huy hiệu ACTIVE với tên, biểu tượng và điều kiện chuẩn")
    void seedsSevenActiveDefaultBadges() {
        List<Map<String, Object>> rows = jdbc.queryForList(
            "SELECT code, name, icon_url, status, rule::text AS rule FROM badges ORDER BY code");

        assertThat(rows).hasSize(7);
        assertThat(rows).allSatisfy(row -> assertThat(row.get("status")).isEqualTo("ACTIVE"));
        assertThat(rows).extracting(r -> (String) r.get("code")).containsExactlyInAnyOrder(
            "BADGE_CHECKIN_FIRST",
            "BADGE_DAYS_010",
            "BADGE_DAYS_050",
            "BADGE_DAYS_100",
            "BADGE_STREAK_07",
            "BADGE_STREAK_30",
            "BADGE_STREAK_90");
        assertThat(jdbc.queryForObject("SELECT name FROM badges WHERE code = 'BADGE_STREAK_07'", String.class))
            .isEqualTo("Chuỗi 7 ngày tập");
    }

    @Test
    @DisplayName("Ràng buộc CHECK ck_badges_status chặn trạng thái DELETED và ck_badges_rule chặn loại/mốc sai")
    void checkConstraintsRejectInvalidStatusAndRules() {
        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_BAD_STATUS', 'Sai trạng thái', '{"type":"STREAK","days":5}'::jsonb, 'DELETED')"""))
            .isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_BAD_TYPE', 'Sai loại', '{"type":"LEVEL","days":5}'::jsonb, 'ACTIVE')"""))
            .isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_ZERO_DAYS', 'Mốc 0', '{"type":"STREAK","days":0}'::jsonb, 'ACTIVE')"""))
            .isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_OVER_COUNT', 'Mốc 366', '{"type":"CHECKIN_COUNT","count":366}'::jsonb, 'ACTIVE')"""))
            .isInstanceOf(DataIntegrityViolationException.class);

        // Số viết dạng chuỗi phải bị ck_badges_rule chặn (jsonb_typeof = number)
        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_STR_DAYS', 'Mốc chuỗi', '{"type":"STREAK","days":"7"}'::jsonb, 'ACTIVE')"""))
            .isInstanceOf(DataIntegrityViolationException.class);

        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_STR_COUNT', 'Mốc chuỗi', '{"type":"CHECKIN_COUNT","count":"10"}'::jsonb, 'ACTIVE')"""))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Chỉ mục duy nhất uq_badges_active_rule chặn hai huy hiệu ACTIVE cùng điều kiện nhưng cho phép INACTIVE")
    void partialUniqueIndexRejectsDuplicateActiveRuleOnly() {
        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_DUP_ACTIVE', 'Trùng điều kiện ACTIVE', '{"type":"STREAK","days":7}'::jsonb, 'ACTIVE')"""))
            .isInstanceOf(DataIntegrityViolationException.class);

        jdbc.update("""
            INSERT INTO badges (code, name, rule, status)
            VALUES ('TEST_DUP_INACTIVE', 'Trùng điều kiện INACTIVE', '{"type":"STREAK","days":7}'::jsonb, 'INACTIVE')""");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM badges WHERE code = 'TEST_DUP_INACTIVE'", Long.class))
            .isEqualTo(1L);
    }
}
