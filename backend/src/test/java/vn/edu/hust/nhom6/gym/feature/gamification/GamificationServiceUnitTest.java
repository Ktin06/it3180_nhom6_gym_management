package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.checkin.event.CheckinRecordedEvent;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.AchievementsDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeRequest;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeUpdateRequest;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.EarnedBadgeDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.LeaderboardDto;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.Badge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeRule;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.MemberBadge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;
import vn.edu.hust.nhom6.gym.feature.gamification.listener.BadgeAwardListener;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.BadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository.LeaderboardQueryRow;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.GamificationQueryRepository.MemberProfileRow;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.MemberBadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.service.AchievementService;
import vn.edu.hust.nhom6.gym.feature.gamification.service.BadgeAwardService;
import vn.edu.hust.nhom6.gym.feature.gamification.service.BadgeCatalogService;
import vn.edu.hust.nhom6.gym.feature.gamification.service.LeaderboardService;
import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator.StreakStatus;

/**
 * Kiểm thử đơn vị không cần Docker cho các service, listener, DTO và ánh xạ JSON của F19.
 */
class GamificationServiceUnitTest {
    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-10T02:00:00Z"); // 09:00 10/12/2026 giờ VN
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private BadgeRepository badgeRepo;
    private MemberBadgeRepository memberBadgeRepo;
    private GamificationQueryRepository queryRepo;
    private VnTime vnTime;

    @BeforeEach
    void setUp() {
        badgeRepo = mock(BadgeRepository.class);
        memberBadgeRepo = mock(MemberBadgeRepository.class);
        queryRepo = mock(GamificationQueryRepository.class);
        vnTime = new VnTime(Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("BadgeRule tuần tự hóa và giải mã chính xác hai định dạng STREAK và CHECKIN_COUNT")
    void badgeRuleRoundTripsJson() {
        BadgeRule streak = new BadgeRule(RuleType.STREAK, 7);
        assertThat(streak.toJson()).isEqualTo("{\"type\":\"STREAK\",\"days\":7}");
        assertThat(BadgeRule.fromJson(streak.toJson())).isEqualTo(streak);

        BadgeRule count = new BadgeRule(RuleType.CHECKIN_COUNT, 50);
        assertThat(count.toJson()).isEqualTo("{\"type\":\"CHECKIN_COUNT\",\"count\":50}");
        assertThat(BadgeRule.fromJson(count.toJson())).isEqualTo(count);
    }

    @Test
    @DisplayName("EarnedBadgeDto và LeaderboardDto xuất đúng tên trường JSON isNew, me và không lộ định danh")
    void dtosSerializeExpectedJsonKeys() {
        EarnedBadgeDto earned = new EarnedBadgeDto("BADGE_DAYS_010", "10 ngày tập", null, "star",
            RuleType.CHECKIN_COUNT, 10, OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC), true);
        String json = JSON.writeValueAsString(earned);
        assertThat(json).contains("\"isNew\":true").doesNotContain("\"new\":");

        LeaderboardDto emptyBoard = new LeaderboardDto("CN Cầu Giấy", "2026-12", List.of(), null, 0);
        String boardJson = JSON.writeValueAsString(emptyBoard);
        assertThat(boardJson).contains("\"myRank\":null").contains("\"myDays\":0");
    }

    @Test
    @DisplayName("BadgeAwardListener nuốt ngoại lệ khi BadgeAwardService ném lỗi để không làm hỏng check-in")
    void listenerSwallowsException() {
        BadgeAwardService failing = mock(BadgeAwardService.class);
        org.mockito.Mockito.doThrow(new RuntimeException("DB error"))
            .when(failing).awardAfterCheckin(eq(10L), any());
        BadgeAwardListener listener = new BadgeAwardListener(failing);

        listener.onCheckinRecorded(new CheckinRecordedEvent(
            1L, 10L, 1L, LocalDate.of(2026, 12, 10), OffsetDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC)));

        verify(failing).awardAfterCheckin(eq(10L), any());
    }

    @Test
    @DisplayName("AchievementService cấp bù, gắn isNew đúng biên 7 ngày và xếp inProgress theo phần trăm giảm dần")
    void achievementServiceComputesEarnedAndInProgressCorrectly() throws Exception {
        Badge bFirst = badge(1L, "BADGE_CHECKIN_FIRST", "Lần đầu đi tập", RuleType.CHECKIN_COUNT, 1, BadgeStatus.ACTIVE);
        Badge bDays10 = badge(2L, "BADGE_DAYS_010", "10 ngày tập", RuleType.CHECKIN_COUNT, 10, BadgeStatus.ACTIVE);
        Badge bStreak7 = badge(3L, "BADGE_STREAK_07", "Chuỗi 7 ngày", RuleType.STREAK, 7, BadgeStatus.ACTIVE);
        Badge bInactive = badge(4L, "BADGE_OLD", "Huy hiệu cũ", RuleType.STREAK, 30, BadgeStatus.INACTIVE);

        when(queryRepo.findMemberProfileByUserId(99L))
            .thenReturn(Optional.of(new MemberProfileRow(10L, 1L, "CN Cầu Giấy", "Nguyễn Văn An")));
        when(queryRepo.findDistinctCheckinDates(10L)).thenReturn(List.of(
            LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21),
            LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 23),
            LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 9)));
        when(badgeRepo.findByStatusOrderByIdAscForShare(BadgeStatus.ACTIVE)).thenReturn(List.of(bFirst, bDays10, bStreak7));
        when(badgeRepo.findAllByOrderByIdAsc()).thenReturn(List.of(bFirst, bDays10, bStreak7, bInactive));
        when(memberBadgeRepo.findBadgeIdsByMemberId(10L)).thenReturn(Set.of(1L));

        MemberBadge earnedNew = MemberBadge.create(10L, 1L, OffsetDateTime.parse("2026-12-04T01:00:00Z")); // 08:00 04/12 VN
        MemberBadge earnedOld = MemberBadge.create(10L, 4L, OffsetDateTime.parse("2026-12-03T16:30:00Z")); // 23:30 03/12 VN
        when(memberBadgeRepo.findByMemberIdOrderByEarnedAtDescIdDesc(10L)).thenReturn(List.of(earnedNew, earnedOld));

        BadgeAwardService awardService = new BadgeAwardService(badgeRepo, memberBadgeRepo, queryRepo, vnTime);
        AchievementService service = new AchievementService(queryRepo, badgeRepo, memberBadgeRepo, awardService, vnTime);

        AchievementsDto dto = service.getMyAchievements(new CurrentUser(99L, UserRole.MEMBER));

        assertThat(dto.currentStreak()).isEqualTo(3);
        assertThat(dto.longestStreak()).isEqualTo(4);
        assertThat(dto.totalDays()).isEqualTo(7);
        assertThat(dto.streakStatus()).isEqualTo(StreakStatus.SAFE);
        assertThat(dto.earned()).hasSize(2);
        assertThat(dto.earned().get(0).isNew()).isTrue();
        assertThat(dto.earned().get(1).code()).isEqualTo("BADGE_OLD");
        assertThat(dto.earned().get(1).isNew()).isFalse();
        assertThat(dto.inProgress()).extracting(p -> p.code()).containsExactly("BADGE_DAYS_010", "BADGE_STREAK_07");
        assertThat(dto.inProgress().get(0).progress()).isEqualTo(7);
        assertThat(dto.inProgress().get(1).progress()).isEqualTo(4);
    }

    @Test
    @DisplayName("LeaderboardService sắp xếp người đồng hạng theo tên rút gọn, cắt 10 dòng và trả đúng myRank")
    void leaderboardServiceSortsTiesAndSlicesTopTen() {
        when(queryRepo.findMemberProfileByUserId(100L))
            .thenReturn(Optional.of(new MemberProfileRow(11L, 1L, "Chi nhánh Cầu Giấy", "Nguyễn Văn Kiên")));
        when(queryRepo.findBranchMonthlyLeaderboard(eq(1L), eq(LocalDate.of(2026, 12, 1)),
                eq(LocalDate.of(2026, 12, 10)), any()))
            .thenReturn(List.of(
                new LeaderboardQueryRow(1L, "Nguyễn Anh Tú", 15, 1),
                new LeaderboardQueryRow(2L, "Trần Thị Hà", 15, 1),
                new LeaderboardQueryRow(3L, "Lê Văn A", 12, 3),
                new LeaderboardQueryRow(4L, "Lê Văn B", 11, 4),
                new LeaderboardQueryRow(5L, "Lê Văn C", 10, 5),
                new LeaderboardQueryRow(6L, "Lê Văn D", 9, 6),
                new LeaderboardQueryRow(7L, "Lê Văn E", 8, 7),
                new LeaderboardQueryRow(8L, "Lê Văn F", 7, 8),
                new LeaderboardQueryRow(9L, "Lê Văn G", 6, 9),
                new LeaderboardQueryRow(10L, "Lê Văn H", 5, 10),
                new LeaderboardQueryRow(11L, "Nguyễn Văn Kiên", 4, 11)));

        LeaderboardService service = new LeaderboardService(queryRepo, vnTime);
        LeaderboardDto dto = service.getMyLeaderboard(new CurrentUser(100L, UserRole.MEMBER));

        assertThat(dto.branchName()).isEqualTo("Chi nhánh Cầu Giấy");
        assertThat(dto.month()).isEqualTo("2026-12");
        assertThat(dto.top()).hasSize(10);
        assertThat(dto.top().get(0).displayName()).isEqualTo("Hà T.T.");
        assertThat(dto.top().get(1).displayName()).isEqualTo("Tú N.A.");
        assertThat(dto.myRank()).isEqualTo(11);
        assertThat(dto.myDays()).isEqualTo(4);
    }

    @Test
    @DisplayName("BadgeCatalogService kiểm đủ quy tắc biên mốc, trùng mã, trùng điều kiện và khóa điều kiện khi đã cấp")
    void badgeCatalogServiceEnforcesBusinessRules() throws Exception {
        BadgeCatalogService service = new BadgeCatalogService(badgeRepo, memberBadgeRepo);
        Badge existing = badge(5L, "BADGE_STREAK_07", "Chuỗi 7 ngày tập", RuleType.STREAK, 7, BadgeStatus.ACTIVE);

        assertThatThrownBy(() -> service.create(new BadgeRequest("BADGE_ZERO", "Mốc 0", null, "fire", RuleType.STREAK, 0)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Mốc của huy hiệu phải từ 1 đến 365 ngày.");

        when(badgeRepo.existsByCode("BADGE_STREAK_07")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new BadgeRequest("BADGE_STREAK_07", "Trùng", null, "fire", RuleType.STREAK, 14)))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Mã huy hiệu đã tồn tại.");

        when(badgeRepo.existsByCode("BADGE_DUP_RULE")).thenReturn(false);
        when(badgeRepo.findByStatusOrderByIdAsc(BadgeStatus.ACTIVE)).thenReturn(List.of(existing));
        assertThatThrownBy(() -> service.create(new BadgeRequest("BADGE_DUP_RULE", "Trùng đk", null, "fire", RuleType.STREAK, 7)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Đã có huy hiệu đang dùng với cùng điều kiện.");

        when(badgeRepo.findByIdForUpdate(5L)).thenReturn(Optional.of(existing));
        when(memberBadgeRepo.countByBadgeId(5L)).thenReturn(3L);
        assertThatThrownBy(() -> service.update(5L, new BadgeUpdateRequest("Tuần vàng", null, "fire", RuleType.STREAK, 10)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Huy hiệu đã có hội viên đạt, không thể đổi điều kiện. Hãy ngừng dùng và tạo huy hiệu mới.");

        verify(badgeRepo, never()).saveAndFlush(any());

        // Bắt lỗi vi phạm uq_badges_active_rule từ PostgreSQL -> chuyển thành 422
        when(badgeRepo.existsByCode("BADGE_RACE")).thenReturn(false);
        when(badgeRepo.findByStatusOrderByIdAsc(BadgeStatus.ACTIVE)).thenReturn(List.of());
        when(badgeRepo.saveAndFlush(any(Badge.class)))
            .thenThrow(new DataIntegrityViolationException("duplicate key violates unique constraint \"uq_badges_active_rule\""));
        assertThatThrownBy(() -> service.create(new BadgeRequest("BADGE_RACE", "Trùng race", null, "fire", RuleType.STREAK, 14)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Đã có huy hiệu đang dùng với cùng điều kiện.");

        // Bean validation checks
        assertThat(VALIDATOR.validate(new BadgeRequest("bad code", "", null, "invalid_icon", null, null)))
            .hasSizeGreaterThanOrEqualTo(5);
    }

    @Test
    @DisplayName("BadgeRequest và BadgeUpdateRequest từ chối số thực (7.9) và chuỗi (\"7\") cho threshold")
    void thresholdRejectsFloatAndString() {
        assertThatThrownBy(() -> JSON.readValue(
            """
            {"code":"BADGE_FLOAT","name":"Số lẻ","ruleType":"STREAK","threshold":7.9}""",
            BadgeRequest.class))
            .isInstanceOf(JacksonException.class);

        assertThatThrownBy(() -> JSON.readValue(
            """
            {"name":"Số lẻ","ruleType":"STREAK","threshold":7.9}""",
            BadgeUpdateRequest.class))
            .isInstanceOf(JacksonException.class);

        assertThatThrownBy(() -> JSON.readValue(
            """
            {"code":"BADGE_STR","name":"Chuỗi","ruleType":"STREAK","threshold":"7"}""",
            BadgeRequest.class))
            .isInstanceOf(JacksonException.class);

        BadgeRequest valid = JSON.readValue(
            """
            {"code":"BADGE_OK","name":"Hợp lệ","ruleType":"STREAK","threshold":7}""",
            BadgeRequest.class);
        assertThat(valid.threshold()).isEqualTo(7);

        BadgeRequest nullThreshold = JSON.readValue(
            """
            {"code":"BADGE_NULL","name":"Thiếu mốc","ruleType":"STREAK","threshold":null}""",
            BadgeRequest.class);
        assertThat(nullThreshold.threshold()).isNull();
    }

    private static Badge badge(Long id, String code, String name, RuleType type, int threshold, BadgeStatus status)
            throws Exception {
        Badge b = Badge.create(code, name, null, "fire", new BadgeRule(type, threshold));
        if (status == BadgeStatus.INACTIVE) {
            b.deactivate();
        }
        Field idField = BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(b, id);
        return b;
    }
}
