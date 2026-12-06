package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator;
import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator.StreakStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator.StreakSummary;

/**
 * Kiểm thử đơn vị thuần cho {@link StreakCalculator} (T003, BR-F19-02, BR-F19-03).
 */
class StreakCalculatorTest {

    @Test
    @DisplayName("TC-F19.1.1-02a: Đạt chuỗi 7 ngày tập có nghỉ xen kẽ tối đa 1 ngày ở giữa")
    void streakWithOneDayRestGapsCountsOnlyWorkoutDays() {
        List<LocalDate> dates = List.of(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 9),
            LocalDate.of(2026, 12, 10));

        StreakSummary summary = StreakCalculator.calculate(dates, LocalDate.of(2026, 12, 10));

        assertThat(summary.currentStreak()).isEqualTo(7);
        assertThat(summary.longestStreak()).isEqualTo(7);
        assertThat(summary.totalDays()).isEqualTo(7);
        assertThat(summary.lastCheckinDate()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(summary.streakStatus()).isEqualTo(StreakStatus.SAFE);
    }

    @Test
    @DisplayName("TC-F19.1.1-03a: Nghỉ 2 ngày liên tiếp làm đứt chuỗi hiện tại về 1")
    void twoConsecutiveRestDaysBreaksStreak() {
        List<LocalDate> dates = List.of(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 3),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2026, 12, 6),
            // Nghỉ ngày 07 và 08/12 (2 ngày liên tiếp)
            LocalDate.of(2026, 12, 9));

        StreakSummary summary = StreakCalculator.calculate(dates, LocalDate.of(2026, 12, 9));

        assertThat(summary.currentStreak()).isEqualTo(1);
        assertThat(summary.longestStreak()).isEqualTo(6);
        assertThat(summary.totalDays()).isEqualTo(7);
        assertThat(summary.streakStatus()).isEqualTo(StreakStatus.SAFE);
    }

    @Test
    @DisplayName("TC-F19.1.1-06a: Ngày bảo lưu gói tập không có ngoại lệ, nghỉ 06–12/12 làm chuỗi về 1")
    void freezePeriodDoesNotPreserveStreak() {
        List<LocalDate> dates = List.of(
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 2),
            LocalDate.of(2026, 12, 3),
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 5),
            // Bảo lưu 06–12/12 không check-in
            LocalDate.of(2026, 12, 13));

        StreakSummary summary = StreakCalculator.calculate(dates, LocalDate.of(2026, 12, 13));

        assertThat(summary.currentStreak()).isEqualTo(1);
        assertThat(summary.longestStreak()).isEqualTo(5);
        assertThat(summary.totalDays()).isEqualTo(6);
        assertThat(summary.lastCheckinDate()).isEqualTo(LocalDate.of(2026, 12, 13));
    }

    @Test
    @DisplayName("TC-F19.2.1-01a: Tính đúng chuỗi hiện tại, chuỗi dài nhất, tổng số ngày và ngày tập gần nhất")
    void calculatesCurrentLongestTotalAndLastCheckinDate() {
        List<LocalDate> dates = List.of(
            LocalDate.of(2026, 11, 20),
            LocalDate.of(2026, 11, 21),
            LocalDate.of(2026, 11, 22),
            LocalDate.of(2026, 11, 23),
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 9));

        StreakSummary summary = StreakCalculator.calculate(dates, LocalDate.of(2026, 12, 10));

        assertThat(summary.currentStreak()).isEqualTo(3);
        assertThat(summary.longestStreak()).isEqualTo(4);
        assertThat(summary.totalDays()).isEqualTo(7);
        assertThat(summary.lastCheckinDate()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(summary.streakStatus()).isEqualTo(StreakStatus.SAFE);
    }

    @Test
    @DisplayName("TC-F19.2.1-02a: Chuỗi còn giữ (AT_RISK) khi tập gần nhất là hôm kia, về 0 (NONE) khi cách 3 ngày và khi rỗng")
    void handlesAtRiskExpiredAndEmptyDates() {
        List<LocalDate> fiveDayRun = List.of(
            LocalDate.of(2026, 12, 4),
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2026, 12, 6),
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 8));

        StreakSummary atRisk = StreakCalculator.calculate(fiveDayRun, LocalDate.of(2026, 12, 10));
        assertThat(atRisk.currentStreak()).isEqualTo(5);
        assertThat(atRisk.longestStreak()).isEqualTo(5);
        assertThat(atRisk.streakStatus()).isEqualTo(StreakStatus.AT_RISK);

        StreakSummary expired = StreakCalculator.calculate(fiveDayRun, LocalDate.of(2026, 12, 11));
        assertThat(expired.currentStreak()).isZero();
        assertThat(expired.longestStreak()).isEqualTo(5);
        assertThat(expired.totalDays()).isEqualTo(5);
        assertThat(expired.lastCheckinDate()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(expired.streakStatus()).isEqualTo(StreakStatus.NONE);

        StreakSummary empty = StreakCalculator.calculate(List.of(), LocalDate.of(2026, 12, 10));
        assertThat(empty.currentStreak()).isZero();
        assertThat(empty.longestStreak()).isZero();
        assertThat(empty.totalDays()).isZero();
        assertThat(empty.lastCheckinDate()).isNull();
        assertThat(empty.streakStatus()).isEqualTo(StreakStatus.NONE);
    }
}
