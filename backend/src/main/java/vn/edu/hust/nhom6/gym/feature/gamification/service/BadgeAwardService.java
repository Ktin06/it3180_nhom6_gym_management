package vn.edu.hust.nhom6.gym.feature.gamification.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.Badge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeRule;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.BadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.MemberBadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator.StreakSummary;

/**
 * Nghiệp vụ xét và cấp huy hiệu cho hội viên (UC-F19.1, BR-F19-04, BR-F19-05, BR-F19-06).
 *
 * <ul>
 *   <li>{@link #awardAfterCheckin}: chạy trong giao dịch mới ({@code REQUIRES_NEW}) sau khi giao dịch check-in đã
 *       commit; so {@code STREAK} với <b>chuỗi hiện tại</b>, {@code CHECKIN_COUNT} với tổng số ngày tập; ghi
 *       {@code earned_at = checkedInAt}.</li>
 *   <li>{@link #awardCatchUp}: chạy khi hội viên mở màn thành tích; so {@code STREAK} với <b>chuỗi dài nhất</b>
 *       để cấp bù huy hiệu mới thêm hoặc lần xét trước bị lỗi; ghi {@code earned_at = now}.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class BadgeAwardService {
    private final BadgeRepository badges;
    private final MemberBadgeRepository memberBadges;
    private final GamificationQueryRepository queries;
    private final VnTime time;

    /**
     * Xét và cấp mọi huy hiệu {@code ACTIVE} hội viên vừa đạt sau một lượt check-in (UC-F19.1).
     * Mở giao dịch mới {@code REQUIRES_NEW} để tách hoàn toàn khỏi giao dịch check-in đã commit.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void awardAfterCheckin(Long memberId, OffsetDateTime checkedInAt) {
        LocalDate referenceDate = time.toVnDate(checkedInAt);
        StreakSummary summary = StreakCalculator.calculate(queries.findDistinctCheckinDates(memberId), referenceDate);
        awardMatchingBadges(memberId, summary.currentStreak(), summary.totalDays(), checkedInAt);
    }

    /**
     * Xét cấp bù mọi huy hiệu {@code ACTIVE} hội viên chưa có dựa trên chuỗi dài nhất và tổng số ngày tập
     * (BR-F19-05, UC-F19.1 A2). Trả về kết quả {@link StreakSummary} để tránh truy vấn lại {@code checkins}.
     */
    @Transactional
    public StreakSummary awardCatchUp(Long memberId) {
        OffsetDateTime now = time.now();
        LocalDate today = time.today();
        StreakSummary summary = StreakCalculator.calculate(queries.findDistinctCheckinDates(memberId), today);
        awardMatchingBadges(memberId, summary.longestStreak(), summary.totalDays(), now);
        return summary;
    }

    private void awardMatchingBadges(Long memberId, int streakValue, int totalDays, OffsetDateTime earnedAt) {
        // Khóa chia sẻ (FOR SHARE) để không chạy chồng với luồng sửa điều kiện huy hiệu (FOR UPDATE, BR-F19-11).
        List<Badge> activeBadges = badges.findByStatusOrderByIdAscForShare(BadgeStatus.ACTIVE);
        if (activeBadges.isEmpty()) {
            return;
        }
        Set<Long> earnedIds = memberBadges.findBadgeIdsByMemberId(memberId);
        for (Badge badge : activeBadges) {
            if (earnedIds.contains(badge.getId())) {
                continue;
            }
            BadgeRule rule = badge.parsedRule();
            int actual = rule.type() == RuleType.STREAK ? streakValue : totalDays;
            if (actual >= rule.threshold()) {
                memberBadges.insertIgnore(memberId, badge.getId(), earnedAt);
            }
        }
    }
}
