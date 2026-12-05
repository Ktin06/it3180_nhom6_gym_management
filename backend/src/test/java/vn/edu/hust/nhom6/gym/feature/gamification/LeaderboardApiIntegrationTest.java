package vn.edu.hust.nhom6.gym.feature.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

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
 * Kiểm thử tích hợp {@code GET /api/v1/me/leaderboard} (T020, US-F19.3.1, AC-F19.3.1-01 đến -09).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class LeaderboardApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    GamificationFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 20, 10, 0));
        f = new GamificationFixtures(jdbc, tokens);
        f.reset();
    }

    private void addWorkoutDays(MemberAccount member, Long branchId, int daysCount) {
        Long msId = f.timeMembership(member.memberId());
        for (int day = 1; day <= daysCount; day++) {
            f.insertCheckinDay(member.memberId(), msId, branchId, LocalDate.of(2026, 12, day));
        }
    }

    @Test
    @DisplayName("TC-F19.3.1-01a: Xếp bảng theo số ngày tập trong tháng giảm dần và trả đúng myRank, myDays")
    void ranksMembersByMonthlyWorkoutDaysDescending() throws Exception {
        MemberAccount a = f.member(f.cn01, "Nguyễn Văn An", true);
        MemberAccount b = f.member(f.cn01, "Trần Văn Bình", true);
        MemberAccount c = f.member(f.cn01, "Lê Văn Cường", true);
        addWorkoutDays(a, f.cn01, 12);
        addWorkoutDays(b, f.cn01, 9);
        addWorkoutDays(c, f.cn01, 15);

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(a.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.month").value("2026-12"))
            .andExpect(jsonPath("$.top.length()").value(3))
            .andExpect(jsonPath("$.top[0].rank").value(1))
            .andExpect(jsonPath("$.top[0].displayName").value("Cường L.V."))
            .andExpect(jsonPath("$.top[0].days").value(15))
            .andExpect(jsonPath("$.top[0].me").value(false))
            .andExpect(jsonPath("$.top[1].rank").value(2))
            .andExpect(jsonPath("$.top[1].displayName").value("An N.V."))
            .andExpect(jsonPath("$.top[1].days").value(12))
            .andExpect(jsonPath("$.top[1].me").value(true))
            .andExpect(jsonPath("$.top[2].rank").value(3))
            .andExpect(jsonPath("$.top[2].days").value(9))
            .andExpect(jsonPath("$.myRank").value(2))
            .andExpect(jsonPath("$.myDays").value(12));
    }

    @Test
    @DisplayName("TC-F19.3.1-02a: Bằng số ngày tập thì cùng hạng và hạng tiếp theo nhảy cóc (1, 1, 3)")
    void tiesShareRankAndSkipNextRank() throws Exception {
        MemberAccount a = f.member(f.cn01, "Nguyễn Anh Tú", true);
        MemberAccount c = f.member(f.cn01, "Trần Thị Hà", true);
        MemberAccount b = f.member(f.cn01, "Phạm Minh Đức", true);
        addWorkoutDays(a, f.cn01, 15);
        addWorkoutDays(c, f.cn01, 15);
        addWorkoutDays(b, f.cn01, 9);

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(b.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top[0].rank").value(1))
            .andExpect(jsonPath("$.top[0].days").value(15))
            .andExpect(jsonPath("$.top[1].rank").value(1))
            .andExpect(jsonPath("$.top[1].days").value(15))
            .andExpect(jsonPath("$.top[2].rank").value(3))
            .andExpect(jsonPath("$.top[2].days").value(9))
            .andExpect(jsonPath("$.myRank").value(3));
    }

    @Test
    @DisplayName("TC-F19.3.1-03a: Chỉ tính hội viên cùng chi nhánh nhà nhưng cộng cả lượt tập ở chi nhánh khác")
    void filtersByHomeBranchAndIncludesCrossBranchCheckins() throws Exception {
        MemberAccount a = f.member(f.cn01, "Nguyễn Văn An", true);
        Long msA = f.timeMembership(a.memberId());
        for (int day = 1; day <= 5; day++) {
            f.insertCheckinDay(a.memberId(), msA, f.cn01, LocalDate.of(2026, 12, day));
        }
        for (int day = 6; day <= 8; day++) {
            f.insertCheckinDay(a.memberId(), msA, f.cn02, LocalDate.of(2026, 12, day));
        }

        MemberAccount d = f.member(f.cn02, "Vũ Minh Dũng", true);
        addWorkoutDays(d, f.cn01, 20);

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(a.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top.length()").value(1))
            .andExpect(jsonPath("$.top[0].days").value(8))
            .andExpect(jsonPath("$.myRank").value(1))
            .andExpect(jsonPath("$.myDays").value(8));
    }

    @Test
    @DisplayName("TC-F19.3.1-04a: Chỉ tính tháng hiện tại theo giờ Việt Nam (23:30 30/11 loại, 06:30 01/12 tính)")
    void countsOnlyCurrentVietnamCalendarMonth() throws Exception {
        MemberAccount hv = f.member(f.cn01, "Đặng Thị Hoa", true);
        Long msId = f.timeMembership(hv.memberId());
        // 23:30 30/11 giờ VN = 16:30 UTC 30/11 -> tháng 11, không tính
        f.insertCheckin(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 11, 30),
            GamificationFixtures.vnUtc(LocalDate.of(2026, 11, 30), LocalTime.of(23, 30)));
        // 06:30 01/12 giờ VN = 23:30 UTC 30/11 -> tháng 12, được tính
        f.insertCheckin(hv.memberId(), msId, f.cn01, LocalDate.of(2026, 12, 1),
            GamificationFixtures.vnUtc(LocalDate.of(2026, 12, 1), LocalTime.of(6, 30)));

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(hv.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.month").value("2026-12"))
            .andExpect(jsonPath("$.top.length()").value(1))
            .andExpect(jsonPath("$.top[0].days").value(1))
            .andExpect(jsonPath("$.myRank").value(1))
            .andExpect(jsonPath("$.myDays").value(1));
    }

    @Test
    @DisplayName("TC-F19.3.1-05a: Trả tối đa 10 dòng đầu, luôn có myRank ngoài top 10 và myRank=null khi chưa tập tháng này")
    void limitsTopToTenAndReturnsMyRankOutsideTopOrNullWhenZeroDays() throws Exception {
        MemberAccount viewer13 = null;
        for (int i = 1; i <= 15; i++) {
            MemberAccount m = f.member(f.cn01, "Nguyễn Văn HV" + i, i == 13);
            addWorkoutDays(m, f.cn01, 20 - i);
            if (i == 13) {
                viewer13 = m;
            }
        }
        MemberAccount noWorkout = f.member(f.cn01, "Trần Văn Mới", true);

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(viewer13.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top.length()").value(10))
            .andExpect(jsonPath("$.myRank").value(13))
            .andExpect(jsonPath("$.myDays").value(7));

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(noWorkout.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top.length()").value(10))
            .andExpect(jsonPath("$.myRank").value(nullValue()))
            .andExpect(jsonPath("$.myDays").value(0));
    }

    @Test
    @DisplayName("TC-F19.3.1-06b: Phản hồi bảng xếp hạng dùng tên rút gọn và không lộ memberId, memberCode, phone, email, fullName")
    void hidesPersonalIdentifiersAndShortensNames() throws Exception {
        MemberAccount tu = f.member(f.cn01, "Nguyễn Anh Tú", true);
        MemberAccount viewer = f.member(f.cn01, "Lê Minh Khoa", true);
        addWorkoutDays(tu, f.cn01, 15);
        addWorkoutDays(viewer, f.cn01, 5);

        String rawJson = mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(viewer.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top[0].displayName").value("Tú N.A."))
            .andExpect(jsonPath("$.top[0].me").value(false))
            .andExpect(jsonPath("$.top[1].displayName").value("Khoa L.M."))
            .andExpect(jsonPath("$.top[1].me").value(true))
            .andReturn().getResponse().getContentAsString();

        assertThat(rawJson)
            .doesNotContain("memberId", "memberCode", "phone", "email", "fullName", "avatar")
            .doesNotContain("Nguyễn Anh Tú", tu.code(), tu.phone(), tu.email());
    }

    @Test
    @DisplayName("TC-F19.3.1-07a: Không tính hội viên có trạng thái INACTIVE hoặc đã xóa mềm trên bảng xếp hạng")
    void excludesInactiveAndSoftDeletedMembers() throws Exception {
        MemberAccount active = f.member(f.cn01, "Nguyễn Văn Nam", true);
        MemberAccount inactive = f.memberWithStatus(f.cn01, "Trần Văn Ngừng", "INACTIVE", false);
        MemberAccount deleted = f.memberWithStatus(f.cn01, "Lê Văn Xóa", "ACTIVE", true);
        addWorkoutDays(active, f.cn01, 4);
        addWorkoutDays(inactive, f.cn01, 20);
        addWorkoutDays(deleted, f.cn01, 18);

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(active.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top.length()").value(1))
            .andExpect(jsonPath("$.top[0].displayName").value("Nam N.V."))
            .andExpect(jsonPath("$.myRank").value(1));
    }

    @Test
    @DisplayName("TC-F19.3.1-08a: Chỉ vai trò MEMBER được gọi GET /api/v1/me/leaderboard; nhân viên trả 403, không token trả 401")
    void enforcesMemberOnlyAuthorizationOnLeaderboard() throws Exception {
        mvc.perform(get("/api/v1/me/leaderboard"))
            .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(f.receptionistCn01, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(f.managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(f.trainerCn01, UserRole.TRAINER)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(f.superAdmin, UserRole.SUPER_ADMIN)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F19.3.1-09a: Tính cả hội viên chưa có tài khoản đăng nhập (user_id rỗng) trên bảng xếp hạng")
    void includesMembersWithoutLoginAccount() throws Exception {
        MemberAccount viewer = f.member(f.cn01, "Bùi Thị Lan", true);
        MemberAccount noAccount = f.member(f.cn01, "Đỗ Minh Khôi", false);
        addWorkoutDays(viewer, f.cn01, 3);
        addWorkoutDays(noAccount, f.cn01, 6);

        mvc.perform(get("/api/v1/me/leaderboard").with(f.bearer(viewer.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.top.length()").value(2))
            .andExpect(jsonPath("$.top[0].displayName").value("Khôi Đ.M."))
            .andExpect(jsonPath("$.top[0].days").value(6))
            .andExpect(jsonPath("$.top[0].me").value(false))
            .andExpect(jsonPath("$.myRank").value(2));
    }
}
