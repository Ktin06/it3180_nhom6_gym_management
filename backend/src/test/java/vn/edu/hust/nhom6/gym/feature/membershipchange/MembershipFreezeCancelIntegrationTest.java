package vn.edu.hust.nhom6.gym.feature.membershipchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.membership.service.MembershipLifecycleService;

/**
 * Kiểm thử tích hợp US-F15.3.1 — Hủy yêu cầu bảo lưu, kết thúc bảo lưu sớm
 * (T021: TC-F15.3.1-01a … 05a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipFreezeCancelIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);
    private static final LocalDateTime NOW_VN = TODAY.atTime(9, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private JsonMapper json;

    @Autowired
    private MembershipLifecycleService lifecycleService;

    private Long cn01;
    private Long managerId;
    private Long receptionistId;
    private Long memberId;
    private Long timePkgId;
    private Long sessionPkgId;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW_VN);
        truncateAll();
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);

        managerId = createUser("ql.f15c@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistId = createUser("lt.f15c@gym.vn", UserRole.RECEPTIONIST);
        createStaff(managerId, cn01, "Quản lý");
        createStaff(receptionistId, cn01, "Lễ tân");

        memberId = jdbc.queryForObject("""
            INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
            VALUES (?, 'HV015030', 'Hội viên Cancel', '0915000030', 'ACTIVE') RETURNING id
            """, Long.class, cn01);
        timePkgId = jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, price, status)
            VALUES (?, 'F15K_TIME', 'Gói Cancel', 'TIME', 90, 500000, 'ACTIVE') RETURNING id
            """, Long.class, cn01);
        sessionPkgId = jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
            VALUES (?, 'F15K_SES', 'Gói buổi Cancel', 'SESSION', 30, 10, 500000, 'ACTIVE') RETURNING id
            """, Long.class, cn01);
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.3.1-01a: Lễ tân hủy yêu cầu bảo lưu PENDING trả 200, CANCELLED, gói không đổi")
    void receptionistCancelsPendingFreeze() throws Exception {
        LocalDate end = LocalDate.of(2027, 1, 31);
        Long mId = createMembership("ACTIVE", TODAY.minusDays(10), end, 0);
        Long freezeId = createFreeze(mId, TODAY.plusDays(1), TODAY.plusDays(10), "PENDING");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistId, "lt.f15c@gym.vn", UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(freezeId))
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.membershipEndDate").value(end.toString()));
    }

    @Test
    @DisplayName("TC-F15.3.1-02a: Quản lý kết thúc sớm bảo lưu đang diễn ra (10/12–24/12, hôm nay 15/12) trả lại 10 ngày chưa dùng, gói ACTIVE và check-in được")
    void managerEndsOngoingFreezeEarly() throws Exception {
        // Gói đã được cộng 15 ngày: end_date = 2027-01-15 (ban đầu 2026-12-31)
        Long mId = createMembership("FROZEN", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 1);
        Long upcomingId = createMembership("UPCOMING", LocalDate.of(2027, 1, 16), LocalDate.of(2027, 2, 14), 0);
        Long freezeId = createFreeze(mId, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 24), "APPROVED");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerId, "ql.f15c@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(freezeId))
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.toDate").value("2026-12-14"))
            .andExpect(jsonPath("$.returnedDays").value(10))
            .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.membershipEndDate").value("2027-01-05"));

        // Gói UPCOMING dời ngược 10 ngày
        LocalDate upStart = jdbc.queryForObject("SELECT start_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        LocalDate upEnd = jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        assertThat(upStart).isEqualTo(LocalDate.of(2027, 1, 6));
        assertThat(upEnd).isEqualTo(LocalDate.of(2027, 2, 4));

        // Hội viên check-in được ngay hôm nay
        mvc.perform(post("/api/v1/checkins")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistId, "lt.f15c@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("memberId", memberId))))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F15.3.1-03a: Kết thúc bảo lưu APPROVED trước ngày bắt đầu (from_date > hôm nay) -> CANCELLED, bớt đủ N ngày, freeze_count không giảm")
    void managerCancelsApprovedFreezeBeforeStart() throws Exception {
        // 15 ngày: 20/12 -> 03/01, end_date đã cộng 15 từ 31/12 thành 15/01
        Long mId = createMembership("ACTIVE", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 1);
        Long upcomingId = createMembership("UPCOMING", LocalDate.of(2027, 1, 16), LocalDate.of(2027, 2, 14), 0);
        Long freezeId = createFreeze(mId, LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 3), "APPROVED");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerId, "ql.f15c@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.membershipEndDate").value("2026-12-31"));

        Integer freezeCount = jdbc.queryForObject("SELECT freeze_count FROM memberships WHERE id = ?", Integer.class, mId);
        LocalDate upStart = jdbc.queryForObject("SELECT start_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        assertThat(freezeCount).isEqualTo(1);
        assertThat(upStart).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    @DisplayName("TC-F15.3.1-04a: Lễ tân không được kết thúc sớm bảo lưu APPROVED (403)")
    void receptionistCannotCancelApprovedFreeze() throws Exception {
        Long mId = createMembership("FROZEN", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 1);
        Long freezeId = createFreeze(mId, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 24), "APPROVED");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistId, "lt.f15c@gym.vn", UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F15.3.1-05a: Kết thúc đúng ngày bắt đầu (from_date == today) -> CANCELLED, giữ nguyên to_date, bớt đủ N ngày, gói ACTIVE; hủy lại trả 409")
    void managerEndsFreezeOnStartDateWithoutViolatingConstraint() throws Exception {
        // Hôm nay 15/12, bảo lưu 15/12 -> 29/12 (15 ngày), gói đang FROZEN, end_date đã cộng 15 thành 15/01
        Long mId = createMembership("FROZEN", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 1);
        Long freezeId = createFreeze(mId, TODAY, TODAY.plusDays(14), "APPROVED");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerId, "ql.f15c@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.membershipEndDate").value("2026-12-31"));

        LocalDate storedToDate = jdbc.queryForObject("SELECT to_date FROM membership_freezes WHERE id = ?", LocalDate.class, freezeId);
        assertThat(storedToDate).isEqualTo(TODAY.plusDays(14));

        // Hủy lần nữa -> 409
        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerId, "ql.f15c@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F15.3.1-06a: Hủy bảo lưu APPROVED tương lai khi gói đã chuyển EXPIRED trả 409 đúng câu báo, dữ liệu không đổi")
    void cancelApprovedFreezeWhenMembershipExpiredReturns409() throws Exception {
        Long mId = createMembership("EXPIRED", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 1);
        Long freezeId = createFreeze(mId, TODAY.plusDays(2), TODAY.plusDays(10), "APPROVED");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerId, "ql.f15c@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Gói tập đã hết hạn hoặc không còn hiệu lực."));

        assertThat(jdbc.queryForObject("SELECT status FROM membership_freezes WHERE id = ?", String.class, freezeId))
            .isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, mId))
            .isEqualTo(LocalDate.of(2027, 1, 15));
    }

    @Test
    @DisplayName("TC-F15.2.1-11a: Kết thúc bảo lưu trên gói SESSION đã 0 buổi không dời ngược ngày của gói nối tiếp")
    void cancelApprovedFreezeOnExhaustedSessionDoesNotShiftUpcoming() throws Exception {
        // Gói SESSION đã duyệt bảo lưu 15 ngày (20/12 -> 03/01), hội viên tập hết buổi trước ngày bảo lưu (remaining = 0)
        // nên gói nối tiếp đã được kéo về bắt đầu 20/12..18/01 (30 ngày).
        Long exhaustedId = createSessionMembership("ACTIVE", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 0, 1);
        LocalDate upStartExpected = LocalDate.of(2026, 12, 20);
        LocalDate upEndExpected = LocalDate.of(2027, 1, 18);
        Long upcomingId = createSessionMembership("UPCOMING", upStartExpected, upEndExpected, 10, 0);
        Long freezeId = createFreeze(exhaustedId, LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 3), "APPROVED");

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerId, "ql.f15c@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        LocalDate upStart = jdbc.queryForObject("SELECT start_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        LocalDate upEnd = jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        assertThat(upStart).isEqualTo(upStartExpected);
        assertThat(upEnd).isEqualTo(upEndExpected);
    }

    @Test
    @DisplayName("TC-F15.2.1-11b: Tác vụ nền bỏ qua đóng băng gói SESSION còn 0 buổi để gói cũ EXPIRED, gói nối tiếp ACTIVE và check-in được")
    void dailyJobSkipsFreezingExhaustedSessionAndActivatesUpcoming() throws Exception {
        // Gói SESSION đã hết buổi từ trước (remaining_sessions = 0, không có check-in hôm nay),
        // có bảo lưu APPROVED bắt đầu đúng hôm nay (15/12 -> 29/12), và gói nối tiếp UPCOMING bắt đầu hôm nay.
        Long exhaustedId = createSessionMembership("ACTIVE", LocalDate.of(2026, 11, 1), LocalDate.of(2027, 1, 15), 0, 1);
        Long upcomingId = createSessionMembership("UPCOMING", TODAY, TODAY.plusDays(29), 10, 0);
        createFreeze(exhaustedId, TODAY, TODAY.plusDays(14), "APPROVED");

        lifecycleService.runDaily(TODAY);

        String oldStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, exhaustedId);
        String nextStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, upcomingId);
        assertThat(oldStatus).isEqualTo("EXPIRED");
        assertThat(nextStatus).isEqualTo("ACTIVE");

        // Hội viên check-in được bằng gói nối tiếp vừa kích hoạt
        mvc.perform(post("/api/v1/checkins")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistId, "lt.f15c@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("memberId", memberId))))
            .andExpect(status().isCreated());
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private void truncateAll() {
        DatabaseCleaner.truncate(jdbc,
            "membership_freezes",
            "membership_transfers",
            "checkins",
            "memberships",
            "packages",
            "audit_logs",
            "staff",
            "members",
            "users");
    }

    private Long createUser(String email, UserRole role) {
        return jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
            Long.class, email, role.name());
    }

    private void createStaff(Long userId, Long branchId, String fullName) {
        jdbc.update("INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?)",
            userId, branchId, "NV" + userId, fullName);
    }

    private Long createMembership(String status, LocalDate start, LocalDate end, int freezeCount) {
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date, end_date, freeze_count, status)
            VALUES (?, ?, 'TIME', ?, ?, ?, ?, ?, ?) RETURNING id
            """, Long.class, memberId, timePkgId, cn01, cn01, start, end, freezeCount, status);
    }

    private Long createSessionMembership(String status, LocalDate start, LocalDate end, int remainingSessions, int freezeCount) {
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date, end_date, total_sessions, remaining_sessions, freeze_count, status)
            VALUES (?, ?, 'SESSION', ?, ?, ?, ?, 10, ?, ?, ?) RETURNING id
            """, Long.class, memberId, sessionPkgId, cn01, cn01, start, end, remainingSessions, freezeCount, status);
    }

    private Long createFreeze(Long membershipId, LocalDate fromDate, LocalDate toDate, String status) {
        return jdbc.queryForObject("""
            INSERT INTO membership_freezes (membership_id, requested_by, approved_by, from_date, to_date, status, decided_at)
            VALUES (?, ?, ?, ?, ?, ?, CASE WHEN ? = 'PENDING' THEN NULL ELSE now() END) RETURNING id
            """, Long.class, membershipId, receptionistId, status.equals("PENDING") ? null : managerId,
            fromDate, toDate, status, status);
    }
}
