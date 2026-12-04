package vn.edu.hust.nhom6.gym.feature.gamification.service;

import java.text.Collator;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.LeaderboardDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.LeaderboardRowDto;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository.LeaderboardQueryRow;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository.MemberProfileRow;

/**
 * Nghiệp vụ xem bảng xếp hạng tháng trong chi nhánh nhà của hội viên ({@code GET /api/v1/me/leaderboard}, UC-F19.3).
 *
 * <p>Họ tên được rút gọn trên server qua {@link DisplayNames#shorten} trước khi trả về; phản hồi không chứa bất kỳ
 * trường định danh cá nhân nào của hội viên khác (BR-F19-09).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaderboardService {
    private static final String MEMBER_NOT_FOUND = "Không tìm thấy hồ sơ hội viên.";
    private static final int TOP_LIMIT = 10;
    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi");

    private final GamificationQueryRepository queries;
    private final VnTime time;

    private record RankedMember(Long memberId, int rank, String displayName, int days) { }

    /** Trả top 10 hội viên cùng chi nhánh nhà trong tháng hiện tại và thứ hạng của chính người gọi. */
    public LeaderboardDto getMyLeaderboard(CurrentUser me) {
        MemberProfileRow profile = queries.findMemberProfileByUserId(me.userId())
            .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));

        LocalDate today = time.today();
        YearMonth month = YearMonth.from(today);
        LocalDate monthStart = month.atDay(1);
        OffsetDateTime monthStartUtc = time.dayStart(monthStart);

        List<LeaderboardQueryRow> rawRows = queries.findBranchMonthlyLeaderboard(
            profile.homeBranchId(), monthStart, today, monthStartUtc);

        Collator viCollator = Collator.getInstance(VI_LOCALE);
        Comparator<RankedMember> order = Comparator.comparingInt(RankedMember::rank)
            .thenComparing(RankedMember::displayName, viCollator)
            .thenComparing(RankedMember::displayName)
            .thenComparingLong(RankedMember::memberId);

        List<RankedMember> sorted = rawRows.stream()
            .map(row -> new RankedMember(row.memberId(), row.rank(), DisplayNames.shorten(row.fullName()), row.days()))
            .sorted(order)
            .toList();

        Long myMemberId = profile.memberId();
        List<LeaderboardRowDto> top = sorted.stream()
            .limit(TOP_LIMIT)
            .map(r -> new LeaderboardRowDto(r.rank(), r.displayName(), r.days(), r.memberId().equals(myMemberId)))
            .toList();

        Optional<RankedMember> mine = sorted.stream()
            .filter(r -> r.memberId().equals(myMemberId))
            .findFirst();

        return new LeaderboardDto(
            profile.branchName(),
            month.toString(),
            top,
            mine.map(RankedMember::rank).orElse(null),
            mine.map(RankedMember::days).orElse(0));
    }
}
