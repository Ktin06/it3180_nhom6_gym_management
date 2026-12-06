package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.gamification.GamificationFixtures.MemberAccount;

/**
 * Kiểm thử tích hợp {@code GET /api/v1/me/achievements} (T015, US-F19.2.1, AC-F19.2.1-01 đến -07).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class AchievementApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    GamificationFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 10, 9, 0));
        f = new GamificationFixtures(jdbc, tokens);
        f.reset();
    }

    @AfterEach
    void tearDown() {
        f.restoreDefaultBadges();
    }

    @Test
    @DisplayName("TC-F19.2.1-01b: GET /api/v1/me/achievements trả đúng chuỗi hiện tại, chuỗi dài nhất, tổng ngày tập và ngày tập gần nhất")
    void returnsAccurateStreakAndTotals() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Nguyễn Văn An", true);
        Long msId = f.timeMembership(hv.memberId());
        for (LocalDate d : List.of(
                LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21),
                LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 23),
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 9))) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, d);
        }

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentStreak").value(3))
            .andExpect(jsonPath("$.longestStreak").value(4))
            .andExpect(jsonPath("$.totalDays").value(7))
            .andExpect(jsonPath("$.lastCheckinDate").value("2026-12-09"))
            .andExpect(jsonPath("$.streakStatus").value("SAFE"));
    }

    @Test
    @DisplayName("TC-F19.2.1-02b: Chuỗi còn giữ với streakStatus AT_RISK khi tập gần nhất hôm kia và về 0 NONE khi cách 3 ngày")
    void returnsAtRiskAndExpiredStreakStatus() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Trần Thị Bình", true);
        Long msId = f.timeMembership(hv.memberId());
        for (int day = 4; day <= 8; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, day));
        }

        // Hôm nay 10/12 (cách 08/12 đúng 2 ngày) -> AT_RISK, currentStreak = 5
        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentStreak").value(5))
            .andExpect(jsonPath("$.streakStatus").value("AT_RISK"));

        // Sang ngày 11/12 (cách 08/12 đúng 3 ngày) -> NONE, currentStreak = 0
        clock.setVn(LocalDateTime.of(2026, 12, 11, 9, 0));
        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentStreak").value(0))
            .andExpect(jsonPath("$.longestStreak").value(5))
            .andExpect(jsonPath("$.streakStatus").value("NONE"));
    }

    @Test
    @DisplayName("TC-F19.2.1-03a: Tiến độ huy hiệu chưa đạt hiện đúng progress/threshold và xếp giảm dần theo phần trăm hoàn thành")
    void returnsInProgressBadgesSortedByCompletionDescending() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Lê Quang Cường", true);
        Long msId = f.timeMembership(hv.memberId());
        for (LocalDate d : List.of(
                LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21),
                LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 23),
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 9))) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, d);
        }

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.inProgress[0].code").value("BADGE_DAYS_010"))
            .andExpect(jsonPath("$.inProgress[0].progress").value(7))
            .andExpect(jsonPath("$.inProgress[0].threshold").value(10))
            .andExpect(jsonPath("$.inProgress[1].code").value("BADGE_STREAK_07"))
            .andExpect(jsonPath("$.inProgress[1].progress").value(4))
            .andExpect(jsonPath("$.inProgress[1].threshold").value(7));
    }

    @Test
    @DisplayName("TC-F19.2.1-04a: Huy hiệu đã đạt nay INACTIVE vẫn hiện ở earned; huy hiệu INACTIVE chưa đạt không hiện ở inProgress")
    void inactiveBadgesShownIfEarnedAndHiddenIfUnearned() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Phạm Thị Dung", true);
        f.insertMemberBadge(hv.memberId(), "BADGE_STREAK_30",
            GamificationFixtures.vnUtc(LocalDate.of(2026, 11, 15), LocalTime.of(10, 0)));
        jdbc.update("UPDATE badges SET status = 'INACTIVE' WHERE code IN ('BADGE_STREAK_30', 'BADGE_DAYS_100')");

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.earned[?(@.code == 'BADGE_STREAK_30')]").isNotEmpty())
            .andExpect(jsonPath("$.inProgress[?(@.code == 'BADGE_DAYS_100')]").isEmpty())
            .andExpect(jsonPath("$.inProgress[?(@.code == 'BADGE_STREAK_30')]").isEmpty());
    }

    @Test
    @DisplayName("TC-F19.2.1-05a: Mở API thành tích tự cấp bù huy hiệu mới thêm dựa trên chuỗi dài nhất trong lịch sử")
    void catchUpAwardsNewlyAddedBadgeBasedOnLongestStreak() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Hoàng Văn Em", true);
        Long msId = f.timeMembership(hv.memberId());
        // Chuỗi 12 ngày từ 01 đến 12/11 (nay 10/12 đã đứt chuỗi)
        for (int day = 1; day <= 12; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 11, day));
        }
        jdbc.update("""
            INSERT INTO badges (code, name, description, icon_url, rule, status)
            VALUES ('BADGE_STREAK_10', 'Chuỗi 10 ngày tập', 'Mốc 10 ngày', 'fire',
                    '{"type":"STREAK","days":10}'::jsonb, 'ACTIVE')""");

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currentStreak").value(0))
            .andExpect(jsonPath("$.longestStreak").value(12))
            .andExpect(jsonPath("$.earned[?(@.code == 'BADGE_STREAK_10')]").isNotEmpty());

        assertThat(f.earnedBadgeCodes(hv.memberId())).contains("BADGE_STREAK_10");
    }

    @Test
    @DisplayName("TC-F19.2.1-06a: Chỉ vai trò MEMBER được gọi GET /api/v1/me/achievements; vai trò khác trả 403, không token trả 401")
    void enforcesMemberOnlyAuthorization() throws Exception {
        mvc.perform(get("/api/v1/me/achievements"))
            .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(f.receptionistCn01, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(f.trainerCn01, UserRole.TRAINER)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(f.managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F19.2.1-07a: Huy hiệu đạt trong 7 ngày gần nhất có isNew=true, trước đó isNew=false và không tạo thông báo F10")
    void marksIsNewWithinSevenDaysAndCreatesNoNotifications() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Đỗ Thị Phương", true);
        // Hôm nay 10/12: đạt ngày 04/12 (trong 7 ngày tính cả hôm nay) -> isNew=true; đạt ngày 03/12 -> isNew=false
        f.insertMemberBadge(hv.memberId(), "BADGE_DAYS_010",
            GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 4), LocalTime.of(8, 0)));
        f.insertMemberBadge(hv.memberId(), "BADGE_CHECKIN_FIRST",
            GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 3), LocalTime.of(23, 30)));

        mvc.perform(get("/api/v1/me/achievements").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.earned[0].code").value("BADGE_DAYS_010"))
            .andExpect(jsonPath("$.earned[0].isNew").value(true))
            .andExpect(jsonPath("$.earned[1].code").value("BADGE_CHECKIN_FIRST"))
            .andExpect(jsonPath("$.earned[1].isNew").value(false));

        assertThat(f.count("SELECT count(*) FROM notifications")).isZero();
    }
}
