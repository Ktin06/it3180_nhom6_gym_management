package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.gamification.GamificationFixtures.MemberAccount;
import vn.edu.hust.nhom6.gym.feature.gamification.service.BadgeAwardService;

/**
 * Kiểm thử tích hợp {@link BadgeAwardService} (T011, US-F19.1.1, AC-F19.1.1-01 đến -07).
 */
@SpringBootTest
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BadgeAwardServiceIntegrationTest {

    @Autowired BadgeAwardService badgeAwardService;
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
    @DisplayName("TC-F19.1.1-01a: Lượt check-in đầu tiên được cấp BADGE_CHECKIN_FIRST với earned_at bằng thời điểm check-in")
    void firstCheckinAwardsFirstBadgeWithCheckinTimestamp() {
        MemberAccount hv = f.member(f.cn01, "Nguyễn Văn An", true);
        Long msId = f.timeMembership(hv.memberId());
        OffsetDateTime checkedInAt = GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 10), LocalTime.of(8, 30));
        f.insertCheckin(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, 10), checkedInAt);

        badgeAwardService.awardAfterCheckin(hv.memberId(), checkedInAt);

        assertThat(f.earnedBadgeCodes(hv.memberId())).containsExactly("BADGE_CHECKIN_FIRST");
        assertThat(f.earnedAt(hv.memberId(), "BADGE_CHECKIN_FIRST")).isEqualTo(checkedInAt);
    }

    @Test
    @DisplayName("TC-F19.1.1-02b: Đạt chuỗi 7 ngày tập có nghỉ xen kẽ 1 ngày được cấp BADGE_STREAK_07")
    void sevenDayStreakWithOneDayGapsAwardsStreakBadge() {
        MemberAccount hv = f.member(f.cn01, "Trần Văn Bình", true);
        Long msId = f.timeMembership(hv.memberId());
        List<LocalDate> dates = List.of(
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 9),
            LocalDate.of(2026, 12, 10));
        for (LocalDate d : dates) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, d);
        }

        OffsetDateTime lastAt = GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 10), LocalTime.of(9, 0));
        badgeAwardService.awardAfterCheckin(hv.memberId(), lastAt);

        assertThat(f.earnedBadgeCodes(hv.memberId()))
            .containsExactlyInAnyOrder("BADGE_CHECKIN_FIRST", "BADGE_STREAK_07");
    }

    @Test
    @DisplayName("TC-F19.1.1-03b: Nghỉ 2 ngày liên tiếp làm đứt chuỗi, không cấp BADGE_STREAK_07")
    void twoRestDaysBreaksStreakAndDoesNotAwardStreak7() {
        MemberAccount hv = f.member(f.cn01, "Lê Thị Cúc", true);
        Long msId = f.timeMembership(hv.memberId());
        for (int day = 1; day <= 6; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, day));
        }
        LocalDate resumeDay = LocalDate.of(2026, 12, 9);
        OffsetDateTime resumeAt = GamificationFixtures.vnUtc(resumeDay, LocalTime.of(9, 0));
        f.insertCheckin(hv.memberId(), msId, f.cn01, resumeDay, resumeAt);

        clock.setVn(LocalDateTime.of(2026, 12, 9, 9, 0));
        badgeAwardService.awardAfterCheckin(hv.memberId(), resumeAt);

        assertThat(f.earnedBadgeCodes(hv.memberId())).containsExactly("BADGE_CHECKIN_FIRST");
    }

    @Test
    @DisplayName("TC-F19.1.1-04a: Check-in hai lần trong cùng ngày ở hai chi nhánh chỉ tính 1 ngày, không cấp trùng")
    void duplicateSameDayCheckinAcrossBranchesCountsAsOneDay() {
        MemberAccount hv = f.member(f.cn01, "Phạm Minh Đức", true);
        Long msId = f.timeMembership(hv.memberId());
        for (int day = 1; day <= 9; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 11, day));
        }
        OffsetDateTime morning = GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 10), LocalTime.of(7, 30));
        f.insertCheckin(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, 10), morning);
        badgeAwardService.awardAfterCheckin(hv.memberId(), morning);

        assertThat(f.earnedBadgeCodes(hv.memberId())).contains("BADGE_DAYS_010");
        long countBefore = f.count("SELECT count(*) FROM member_badges WHERE member_id = ?", hv.memberId());

        OffsetDateTime evening = GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 10), LocalTime.of(18, 0));
        f.insertCheckin(hv.memberId(), msId, f.cn02, LocalDate.of(2026, 12, 10), evening);
        badgeAwardService.awardAfterCheckin(hv.memberId(), evening);

        assertThat(f.count("SELECT count(*) FROM member_badges WHERE member_id = ?", hv.memberId()))
            .isEqualTo(countBefore);
        assertThat(f.earnedAt(hv.memberId(), "BADGE_DAYS_010")).isEqualTo(morning);
    }

    @Test
    @DisplayName("TC-F19.1.1-05a: Huy hiệu đã có không cấp lần hai và giữ nguyên earned_at lần đầu")
    void alreadyEarnedBadgeIsNotAwardedTwice() {
        MemberAccount hv = f.member(f.cn01, "Hoàng Gia Hân", true);
        Long msId = f.timeMembership(hv.memberId());
        for (int day = 1; day <= 7; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 11, day));
        }
        OffsetDateTime firstEarnedAt = GamificationFixtures.vnUtc(LocalDate.of(2026, 11, 7), LocalTime.of(9, 0));
        badgeAwardService.awardAfterCheckin(hv.memberId(), firstEarnedAt);

        // Đứt chuỗi rồi tập chuỗi 7 mới từ 04 đến 10/12
        for (int day = 4; day <= 10; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, day));
        }
        OffsetDateTime secondAt = GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 10), LocalTime.of(9, 0));
        badgeAwardService.awardAfterCheckin(hv.memberId(), secondAt);

        assertThat(f.count("""
            SELECT count(*) FROM member_badges mb
            JOIN badges b ON b.id = mb.badge_id
            WHERE mb.member_id = ? AND b.code = 'BADGE_STREAK_07'""", hv.memberId())).isEqualTo(1L);
        assertThat(f.earnedAt(hv.memberId(), "BADGE_STREAK_07")).isEqualTo(firstEarnedAt);
    }

    @Test
    @DisplayName("TC-F19.1.1-06b: Nghỉ trong thời gian bảo lưu gói tập làm đứt chuỗi, không cấp BADGE_STREAK_07")
    void freezePeriodBreaksStreakWhenEvaluatingBadges() {
        MemberAccount hv = f.member(f.cn01, "Vũ Quốc Khánh", true);
        Long msId = f.timeMembership(hv.memberId());
        for (int day = 1; day <= 5; day++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, day));
        }
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, from_date, to_date, reason, status)
            VALUES (?, ?, '2026-12-06', '2026-12-12', 'Đi công tác', 'APPROVED')""",
            msId, f.receptionistCn01);

        LocalDate resume = LocalDate.of(2026, 12, 13);
        OffsetDateTime resumeAt = GamificationFixtures.vnUtc(resume, LocalTime.of(9, 0));
        f.insertCheckin(hv.memberId(), msId, f.cn01, resume, resumeAt);

        clock.setVn(LocalDateTime.of(2026, 12, 13, 9, 0));
        badgeAwardService.awardAfterCheckin(hv.memberId(), resumeAt);

        assertThat(f.earnedBadgeCodes(hv.memberId())).doesNotContain("BADGE_STREAK_07");
    }

    @Test
    @DisplayName("TC-F19.1.1-07a: Huy hiệu đang INACTIVE không được cấp dù hội viên đạt mốc 50 ngày")
    void inactiveBadgeIsNotAwarded() {
        jdbc.update("UPDATE badges SET status = 'INACTIVE' WHERE code = 'BADGE_DAYS_050'");
        MemberAccount hv = f.member(f.cn01, "Đặng Minh Long", true);
        Long msId = f.timeMembership(hv.memberId());
        LocalDate start = LocalDate.of(2026, 10, 1);
        for (int i = 0; i < 50; i++) {
            f.insertCheckinDay(hv.memberId(), msId, f.cn01, start.plusDays(i));
        }
        LocalDate lastDay = start.plusDays(49);
        OffsetDateTime lastAt = GamificationFixtures.vnUtc(lastDay, LocalTime.of(9, 0));

        clock.setVn(lastDay.atTime(9, 0));
        badgeAwardService.awardAfterCheckin(hv.memberId(), lastAt);

        assertThat(f.earnedBadgeCodes(hv.memberId()))
            .contains("BADGE_CHECKIN_FIRST", "BADGE_DAYS_010")
            .doesNotContain("BADGE_DAYS_050");
    }
}
