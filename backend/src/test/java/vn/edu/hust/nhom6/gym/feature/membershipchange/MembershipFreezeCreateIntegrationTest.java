package vn.edu.hust.nhom6.gym.feature.membershipchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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

/**
 * Kiểm thử tích hợp US-F15.1.1 — Tạo yêu cầu bảo lưu gói (T009: TC-F15.1.1-01a … 10a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipFreezeCreateIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
    private static final LocalDateTime NOW_VN = TODAY.atTime(9, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private JsonMapper json;

    private Long cn01;
    private Long cn02;
    private Long ownerId;
    private Long managerCn1Id;
    private Long receptionistCn1Id;
    private Long trainerId;
    private Long memberUserId;
    private Long memberCn1Id;
    private Long memberCn2Id;
    private Long timePkgId;
    private Long sessionPkgId;
    private Long ptPkgId;
    private Long globalTimePkgId;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW_VN);
        truncateAll();

        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time)
            VALUES ('CN02', 'Chi nhánh 2', '06:00', '22:00')
            ON CONFLICT (code) DO NOTHING
            """);
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN02'", Long.class);

        ownerId = createUser("owner.f15@gym.vn", UserRole.SUPER_ADMIN);
        managerCn1Id = createUser("ql1.f15@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistCn1Id = createUser("lt1.f15@gym.vn", UserRole.RECEPTIONIST);
        trainerId = createUser("hlv1.f15@gym.vn", UserRole.TRAINER);
        memberUserId = createUser("hv1.f15@gym.vn", UserRole.MEMBER);

        createStaff(managerCn1Id, cn01, "Quản lý 1");
        createStaff(receptionistCn1Id, cn01, "Lễ tân 1");
        createStaff(trainerId, cn01, "HLV 1");

        memberCn1Id = createMember("HV015001", "0915000001", cn01, "Nguyễn Văn A", memberUserId);
        memberCn2Id = createMember("HV015002", "0915000002", cn02, "Trần Thị B", null);

        timePkgId = createPackage("F15_TIME", "TIME", 90, null, cn01);
        sessionPkgId = createPackage("F15_SES", "SESSION", 90, 10, cn01);
        ptPkgId = createPackage("F15_PT", "PT", 90, 10, cn01);
        globalTimePkgId = createPackage("F15_GTIME", "TIME", 90, null, null);
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.1.1-01a: Lễ tân tạo yêu cầu bảo lưu hợp lệ trả 201, lưu PENDING, gói không đổi")
    void createValidFreezeRequest() throws Exception {
        Long membershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(60), null, 0);

        LocalDate from = TODAY;
        LocalDate to = TODAY.plusDays(14); // 15 ngày

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", from.toString(),
                    "toDate", to.toString(),
                    "reason", "Đi công tác"
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.membershipId").value(membershipId))
            .andExpect(jsonPath("$.memberId").value(memberCn1Id))
            .andExpect(jsonPath("$.memberName").value("Nguyễn Văn A"))
            .andExpect(jsonPath("$.packageName").value("Gói F15_TIME"))
            .andExpect(jsonPath("$.fromDate").value(from.toString()))
            .andExpect(jsonPath("$.toDate").value(to.toString()))
            .andExpect(jsonPath("$.days").value(15))
            .andExpect(jsonPath("$.reason").value("Đi công tác"))
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.requestedBy").value(receptionistCn1Id))
            .andExpect(jsonPath("$.requestedByName").value("Lễ tân 1"));

        String mStatus = jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, membershipId);
        LocalDate mEndDate = jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, membershipId);
        assertThat(mStatus).isEqualTo("ACTIVE");
        assertThat(mEndDate).isEqualTo(TODAY.plusDays(60));
    }

    @Test
    @DisplayName("TC-F15.1.1-02a: Biên FREEZE_MIN_DAYS (7) và FREEZE_MAX_DAYS (30): 7 và 30 ngày trả 201; 6 và 31 ngày trả 422")
    void freezeDaysBoundary() throws Exception {
        Long m7 = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);
        Long m30 = createMembership(memberCn1Id, globalTimePkgId, "TIME", null, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);

        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST);

        // 6 ngày -> 422
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", m7,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(5).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());

        // 31 ngày -> 422
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", m7,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(30).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());

        // 7 ngày -> 201
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", m7,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(6).toString()
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.days").value(7));

        // 30 ngày -> 201
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", m30,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(29).toString()
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.days").value(30));
    }

    @Test
    @DisplayName("TC-F15.1.1-03a: Gói SESSION hết buổi (remaining_sessions = 0) bị từ chối 422")
    void rejectSessionPackageWithZeroRemaining() throws Exception {
        Long membershipId = createMembership(memberCn1Id, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), 0, 0);

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(9).toString()
                ))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Gói tập đã hết buổi, không thể bảo lưu."));
    }

    @Test
    @DisplayName("TC-F15.1.1-04a: Gói không ở trạng thái ACTIVE (UPCOMING, FROZEN, EXPIRED, TRANSFERRED, PENDING) bị từ chối 422")
    void rejectNonActiveMembership() throws Exception {
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST);
        for (String st : new String[] { "UPCOMING", "FROZEN", "EXPIRED", "TRANSFERRED", "PENDING" }) {
            Long mId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, st,
                TODAY.plusDays(1), TODAY.plusDays(30), null, 0);
            mvc.perform(post("/api/v1/membership-freezes")
                    .header(HttpHeaders.AUTHORIZATION, auth)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(Map.of(
                        "membershipId", mId,
                        "fromDate", TODAY.plusDays(1).toString(),
                        "toDate", TODAY.plusDays(10).toString()
                    ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Chỉ bảo lưu được gói đang sử dụng."));
        }
    }

    @Test
    @DisplayName("TC-F15.1.1-05a: Gói đã bảo lưu tối đa FREEZE_MAX_TIMES lần bị từ chối 422")
    void rejectMaxFreezeTimesReached() throws Exception {
        Long membershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 2);

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(9).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.1.1-06a: Gói đã có yêu cầu PENDING trả 409")
    void rejectDuplicatePendingFreeze() throws Exception {
        Long membershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, from_date, to_date, status)
            VALUES (?, ?, ?, ?, 'PENDING')
            """, membershipId, receptionistCn1Id, TODAY.plusDays(1), TODAY.plusDays(10));

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.plusDays(2).toString(),
                    "toDate", TODAY.plusDays(12).toString()
                ))))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F15.1.1-07a: Hội viên còn lịch lớp hoặc buổi PT BOOKED trong khoảng bảo lưu trả 422")
    void rejectWhenBookedScheduleInFreezeRange() throws Exception {
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST);

        // Ca 1: Gói PT có pt_sessions BOOKED trong khoảng bảo lưu
        Long ptMembershipId = createMembership(memberCn1Id, ptPkgId, "PT", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), 5, 0);
        Long staffTrainerId = jdbc.queryForObject("SELECT id FROM staff WHERE user_id = ?", Long.class, trainerId);
        OffsetDateTime ptStart = TODAY.plusDays(3).atTime(10, 0).atZone(ZoneOffset.ofHours(7)).toOffsetDateTime()
            .withOffsetSameInstant(ZoneOffset.UTC);
        jdbc.update("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status, created_by)
            VALUES (?, ?, ?, ?, ?, ?, 'BOOKED', ?)
            """, staffTrainerId, memberCn1Id, ptMembershipId, cn01, ptStart, ptStart.plusHours(1), receptionistCn1Id);

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", ptMembershipId,
                    "fromDate", TODAY.plusDays(1).toString(),
                    "toDate", TODAY.plusDays(10).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());

        // Ca 2: Gói TIME có class_bookings BOOKED trong khoảng bảo lưu
        Long timeMembershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);
        Long roomId = jdbc.queryForObject("""
            INSERT INTO rooms (branch_id, name, capacity) VALUES (?, 'Phòng F15', 20) RETURNING id
            """, Long.class, cn01);
        Long classTypeId = jdbc.queryForObject("""
            INSERT INTO class_types (name) VALUES ('Yoga F15') RETURNING id
            """, Long.class);
        Long scheduleId = jdbc.queryForObject("""
            INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week, start_time, end_time, capacity, valid_from)
            VALUES (?, ?, ?, ?, 1, '08:00', '09:00', 20, ?) RETURNING id
            """, Long.class, cn01, classTypeId, staffTrainerId, roomId, TODAY.minusDays(1));
        OffsetDateTime clsStart = TODAY.plusDays(4).atTime(8, 0).atZone(ZoneOffset.ofHours(7)).toOffsetDateTime()
            .withOffsetSameInstant(ZoneOffset.UTC);
        Long sessionId = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, branch_id, trainer_id, room_id, class_type_id, occurrence_date, start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 20, 'SCHEDULED') RETURNING id
            """, Long.class, scheduleId, cn01, staffTrainerId, roomId, classTypeId, TODAY.plusDays(4), clsStart, clsStart.plusHours(1));
        jdbc.update("""
            INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at)
            VALUES (?, ?, ?, 'BOOKED', now())
            """, sessionId, memberCn1Id, receptionistCn1Id);

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", timeMembershipId,
                    "fromDate", TODAY.plusDays(1).toString(),
                    "toDate", TODAY.plusDays(10).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.1.1-08a: fromDate trước hôm nay hoặc sau end_date của gói bị từ chối 422")
    void rejectInvalidFromDate() throws Exception {
        Long membershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(20), null, 0);
        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST);

        // Trước hôm nay
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.minusDays(1).toString(),
                    "toDate", TODAY.plusDays(7).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());

        // Sau end_date
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.plusDays(21).toString(),
                    "toDate", TODAY.plusDays(30).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.1.1-09a: Phân quyền — chi nhánh khác 404; MEMBER/TRAINER/SUPER_ADMIN 403; không token 401")
    void authorizationAndScope() throws Exception {
        Long cn1Membership = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);
        Long cn2Pkg = createPackage("F15_TIME_CN2", "TIME", 90, null, cn02);
        Long cn2Membership = createMembership(memberCn2Id, cn2Pkg, "TIME", cn02, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);

        String bodyCn1 = json.writeValueAsString(Map.of(
            "membershipId", cn1Membership,
            "fromDate", TODAY.toString(),
            "toDate", TODAY.plusDays(7).toString()
        ));
        String bodyCn2 = json.writeValueAsString(Map.of(
            "membershipId", cn2Membership,
            "fromDate", TODAY.toString(),
            "toDate", TODAY.plusDays(7).toString()
        ));

        // 401 không token
        mvc.perform(post("/api/v1/membership-freezes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bodyCn1))
            .andExpect(status().isUnauthorized());

        // 403 MEMBER, TRAINER, SUPER_ADMIN
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(memberUserId, "hv1.f15@gym.vn", UserRole.MEMBER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bodyCn1))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(trainerId, "hlv1.f15@gym.vn", UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bodyCn1))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(ownerId, "owner.f15@gym.vn", UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bodyCn1))
            .andExpect(status().isForbidden());

        // 404 gói chi nhánh khác
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15@gym.vn", UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(bodyCn2))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F15.1.1-10a: Còn bảo lưu APPROVED chưa kết thúc (to_date >= hôm nay) trả 422; sau to_date gửi được")
    void rejectWhenApprovedFreezeNotYetEnded() throws Exception {
        Long membershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(90), null, 1);
        LocalDate approvedFrom = TODAY.plusDays(5);
        LocalDate approvedTo = TODAY.plusDays(19);
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, approved_by, from_date, to_date, status, decided_at)
            VALUES (?, ?, ?, ?, ?, 'APPROVED', now())
            """, membershipId, receptionistCn1Id, managerCn1Id, approvedFrom, approvedTo);

        String auth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST);

        // Hôm nay < to_date -> 422
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.plusDays(20).toString(),
                    "toDate", TODAY.plusDays(27).toString()
                ))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.detail").value("Gói tập đang có kỳ bảo lưu chưa kết thúc."));

        // Sau to_date (ngày approvedTo + 1) -> 201
        LocalDate nextDay = approvedTo.plusDays(1);
        clock.setVn(nextDay.atTime(9, 0));
        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", nextDay.toString(),
                    "toDate", nextDay.plusDays(6).toString()
                ))))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F15.1.1-04b: Gói đang có chuyển nhượng PENDING bị từ chối tạo bảo lưu 422")
    void rejectFreezeWhenPendingTransferExists() throws Exception {
        Long membershipId = createMembership(memberCn1Id, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(60), null, 0);
        jdbc.update("""
            INSERT INTO membership_transfers (from_membership_id, from_member_id, to_member_id, fee, status, approved_by)
            VALUES (?, ?, ?, 200000, 'PENDING', ?)
            """, membershipId, memberCn1Id, memberCn2Id, receptionistCn1Id);

        mvc.perform(post("/api/v1/membership-freezes")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "membershipId", membershipId,
                    "fromDate", TODAY.toString(),
                    "toDate", TODAY.plusDays(7).toString()
                ))))
            .andExpect(status().isUnprocessableEntity());
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private void truncateAll() {
        DatabaseCleaner.truncate(jdbc,
            "membership_freezes",
            "membership_transfers",
            "pt_sessions",
            "class_bookings",
            "class_sessions",
            "class_schedules",
            "class_types",
            "rooms",
            "memberships",
            "packages",
            "invoice_items",
            "invoices",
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

    private Long createMember(String code, String phone, Long branchId, String fullName, Long userId) {
        return jdbc.queryForObject("""
            INSERT INTO members (home_branch_id, user_id, member_code, full_name, phone, status)
            VALUES (?, ?, ?, ?, ?, 'ACTIVE') RETURNING id
            """, Long.class, branchId, userId, code, fullName, phone);
    }

    private Long createPackage(String code, String type, int durationDays, Integer sessionCount, Long branchId) {
        return jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
            VALUES (?, ?, ?, ?, ?, ?, 500000, 'ACTIVE') RETURNING id
            """, Long.class, branchId, code, "Gói " + code, type, durationDays, sessionCount);
    }

    private Long createMembership(Long memberId, Long packageId, String type, Long branchId, String status,
            LocalDate start, LocalDate end, Integer remaining, int freezeCount) {
        Integer total = remaining == null ? null : Math.max(remaining, 10);
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date,
                                     end_date, total_sessions, remaining_sessions, freeze_count, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
            """, Long.class, memberId, packageId, type, branchId, cn01, start, end, total, remaining, freezeCount, status);
    }
}
