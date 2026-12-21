package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Kiểm thử tích hợp migration {@code V9_08__badges_status_va_danh_muc.sql} (T006, data-model.md mục 4).
 */
@Testcontainers
class BadgeMigrationIntegrationTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrate() {
        // Dùng CSDL riêng để chỉ đọc danh mục do migration tạo, không phụ thuộc fixture của lớp khác.
        var dataSource = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("9.08").load().migrate();
        jdbc = new JdbcTemplate(dataSource);
    }

    @Test
    @DisplayName("Migration nạp đủ đúng 7 huy hiệu ACTIVE với tên, biểu tượng và điều kiện chuẩn")
    void seedsSevenActiveDefaultBadges() {
        var rows = jdbc.queryForList("""
            SELECT code, name, icon_url, status, rule ->> 'type' AS kind,
                   rule ->> 'days' AS days, rule ->> 'count' AS visits
            FROM badges""");

        assertThat(rows).hasSize(7).allSatisfy(row -> assertThat(row.get("status")).isEqualTo("ACTIVE"));
        assertThat(rows).extracting("code", "name", "icon_url", "kind", "days", "visits")
            .containsExactlyInAnyOrder(
                tuple("BADGE_CHECKIN_FIRST", "Lần đầu đi tập", "rocket", "CHECKIN_COUNT", null, "1"),
                tuple("BADGE_DAYS_010", "10 ngày tập", "star", "CHECKIN_COUNT", null, "10"),
                tuple("BADGE_DAYS_050", "50 ngày tập", "trophy", "CHECKIN_COUNT", null, "50"),
                tuple("BADGE_DAYS_100", "100 ngày tập", "crown", "CHECKIN_COUNT", null, "100"),
                tuple("BADGE_STREAK_07", "Chuỗi 7 ngày tập", "fire", "STREAK", "7", null),
                tuple("BADGE_STREAK_30", "Chuỗi 30 ngày tập", "thunderbolt", "STREAK", "30", null),
                tuple("BADGE_STREAK_90", "Chuỗi 90 ngày tập", "heart", "STREAK", "90", null));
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
        assertThat(jdbc.update("DELETE FROM badges WHERE code = 'TEST_DUP_INACTIVE'")).isEqualTo(1);
    }
}
