package vn.edu.hust.nhom6.gym.feature.gamification.service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.AchievementsDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeProgressDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.EarnedBadgeDto;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.Badge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeRule;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.MemberBadge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.BadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository.MemberProfileRow;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.MemberBadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator.StreakSummary;

/**
 * Nghiệp vụ xem thành tích cá nhân của hội viên ({@code GET /api/v1/me/achievements}, UC-F19.2).
 *
 * <p>Trước khi tổng hợp kết quả, gọi {@link BadgeAwardService#awardCatchUp} để cấp bù mọi huy hiệu đang dùng
 * mà hội viên đã đủ điều kiện theo chuỗi dài nhất hoặc tổng số ngày tập (BR-F19-05).
 */
@Service
@RequiredArgsConstructor
public class AchievementService {
    private static final String MEMBER_NOT_FOUND = "Không tìm thấy hồ sơ hội viên.";
    private static final Comparator<BadgeProgressDto> PROGRESS_ORDER = (a, b) -> {
        int byPercentDesc = Long.compare((long) b.progress() * a.threshold(), (long) a.progress() * b.threshold());
        if (byPercentDesc != 0) {
            return byPercentDesc;
        }
        int byThresholdAsc = Integer.compare(a.threshold(), b.threshold());
        if (byThresholdAsc != 0) {
            return byThresholdAsc;
        }
        return a.code().compareTo(b.code());
    };

    private final GamificationQueryRepository queries;
    private final BadgeRepository badges;
    private final MemberBadgeRepository memberBadges;
    private final BadgeAwardService badgeAwardService;
    private final VnTime time;

    /** Trả chuỗi ngày tập, huy hiệu đã đạt (có nhãn {@code isNew}) và tiến độ huy hiệu chưa đạt. */
    @Transactional
    public AchievementsDto getMyAchievements(CurrentUser me) {
        MemberProfileRow profile = queries.findMemberProfileByUserId(me.userId())
            .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));

        StreakSummary summary = badgeAwardService.awardCatchUp(profile.memberId());

        List<Badge> allBadges = badges.findAllByOrderByIdAsc();
        Map<Long, Badge> badgeById = new HashMap<>(allBadges.size());
        for (Badge badge : allBadges) {
            badgeById.put(badge.getId(), badge);
        }

        List<MemberBadge> earnedRecords = memberBadges.findByMemberIdOrderByEarnedAtDescIdDesc(profile.memberId());
        LocalDate newCutoff = time.today().minusDays(6);

        List<EarnedBadgeDto> earned = new ArrayList<>(earnedRecords.size());
        Set<Long> earnedBadgeIds = new HashSet<>(earnedRecords.size());
        for (MemberBadge mb : earnedRecords) {
            Badge badge = badgeById.get(mb.getBadgeId());
            if (badge == null) {
                continue;
            }
            earnedBadgeIds.add(badge.getId());
            BadgeRule rule = badge.parsedRule();
            LocalDate earnedVnDate = time.toVnDate(mb.getEarnedAt());
            boolean isNew = !earnedVnDate.isBefore(newCutoff);
            earned.add(new EarnedBadgeDto(
                badge.getCode(),
                badge.getName(),
                badge.getDescription(),
                badge.getIconUrl(),
                rule.type(),
                rule.threshold(),
                mb.getEarnedAt().withOffsetSameInstant(ZoneOffset.UTC),
                isNew));
        }

        List<BadgeProgressDto> inProgress = allBadges.stream()
            .filter(badge -> badge.getStatus() == BadgeStatus.ACTIVE && !earnedBadgeIds.contains(badge.getId()))
            .map(badge -> {
                BadgeRule rule = badge.parsedRule();
                int currentValue = rule.type() == RuleType.STREAK ? summary.longestStreak() : summary.totalDays();
                int progress = Math.min(currentValue, rule.threshold());
                return new BadgeProgressDto(
                    badge.getCode(),
                    badge.getName(),
                    badge.getDescription(),
                    badge.getIconUrl(),
                    rule.type(),
                    rule.threshold(),
                    progress);
            })
            .sorted(PROGRESS_ORDER)
            .toList();

        return new AchievementsDto(
            summary.currentStreak(),
            summary.longestStreak(),
            summary.totalDays(),
            summary.lastCheckinDate(),
            summary.streakStatus(),
            earned,
            inProgress);
    }
}
