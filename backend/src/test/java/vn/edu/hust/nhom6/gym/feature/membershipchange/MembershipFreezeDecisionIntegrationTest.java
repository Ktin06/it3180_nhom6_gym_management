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
 * Kiểm thử tích hợp US-F15.2.1 — Duyệt/từ chối bảo lưu và chặn đặt lịch F8/F9 trong kỳ bảo lưu
 * (T014, T049, T050: TC-F15.2.1-01a … -03a, -05a … -10a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipFreezeDecisionIntegrationTest {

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
    private Long managerCn2Id;
    private Long receptionistCn1Id;
    private Long trainerUserId;
    private Long trainerStaffId;
    private Long memberUserId;
    private Long memberId;
    private Long timePkgId;
    private Long sessionPkgId;
    private Long ptPkgId;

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

        ownerId = createUser("owner.f15d@gym.vn", UserRole.SUPER_ADMIN);
        managerCn1Id = createUser("ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER);
        managerCn2Id = createUser("ql2.f15d@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistCn1Id = createUser("lt1.f15d@gym.vn", UserRole.RECEPTIONIST);
        trainerUserId = createUser("hlv1.f15d@gym.vn", UserRole.TRAINER);
        memberUserId = createUser("hv1.f15d@gym.vn", UserRole.MEMBER);

        createStaff(managerCn1Id, cn01, "Quản lý 1");
        createStaff(managerCn2Id, cn02, "Quản lý 2");
        createStaff(receptionistCn1Id, cn01, "Lễ tân 1");
        trainerStaffId = createStaff(trainerUserId, cn01, "HLV 1");

        memberId = createMember("HV015010", "0915000010", cn01, "Nguyễn Văn A", memberUserId);

        timePkgId = createPackage("F15D_TIME", "TIME", 90, null, cn01);
        sessionPkgId = createPackage("F15D_SES", "SESSION", 90, 10, cn01);
        ptPkgId = createPackage("F15D_PT", "PT", 90, 10, cn01);
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.2.1-01a: Quản lý duyệt bảo lưu cộng N ngày vào end_date, tăng freeze_count, giữ ACTIVE nếu fromDate > today")
    void approveExtendsEndDate() throws Exception {
        LocalDate oldEnd = LocalDate.of(2026, 12, 31);
        Long mId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE",
            LocalDate.of(2026, 10, 1), oldEnd, null, 0);
        LocalDate from = TODAY.plusDays(1); // 2026-12-06
        LocalDate to = from.plusDays(14);    // 2026-12-20 (15 ngày)
        Long freezeId = createPendingFreeze(mId, from, to);

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(freezeId))
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.approvedBy").value(managerCn1Id))
            .andExpect(jsonPath("$.membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.membershipEndDate").value("2027-01-15"));

        Integer freezeCount = jdbc.queryForObject("SELECT freeze_count FROM memberships WHERE id = ?", Integer.class, mId);
        assertThat(freezeCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F15.2.1-02a: Duyệt bảo lưu dời gói UPCOMING nối tiếp cùng loại, cùng phạm vi chi nhánh")
    void approveShiftsUpcomingMembership() throws Exception {
        LocalDate oldEnd = LocalDate.of(2026, 12, 31);
        Long activeId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE",
            LocalDate.of(2026, 10, 1), oldEnd, null, 0);
        Long upcomingId = createMembership(memberId, timePkgId, "TIME", cn01, "UPCOMING",
            LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 30), null, 0);

        LocalDate from = TODAY.plusDays(1);
        LocalDate to = from.plusDays(14); // 15 ngày
        Long freezeId = createPendingFreeze(activeId, from, to);

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.shiftedUpcoming[0].membershipId").value(upcomingId))
            .andExpect(jsonPath("$.shiftedUpcoming[0].startDate").value("2027-01-16"))
            .andExpect(jsonPath("$.shiftedUpcoming[0].endDate").value("2027-02-14"));

        LocalDate newUpStart = jdbc.queryForObject("SELECT start_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        LocalDate newUpEnd = jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, upcomingId);
        assertThat(newUpStart).isEqualTo(LocalDate.of(2027, 1, 16));
        assertThat(newUpEnd).isEqualTo(LocalDate.of(2027, 2, 14));
    }

    @Test
    @DisplayName("TC-F15.2.1-03a: Duyệt bảo lưu có fromDate = hôm nay thì gói chuyển FROZEN ngay, check-in F4 bị từ chối 422")
    void approveStartingTodayFreezesImmediatelyAndBlocksCheckin() throws Exception {
        Long mId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), TODAY.plusDays(30), null, 0);
        Long freezeId = createPendingFreeze(mId, TODAY, TODAY.plusDays(9)); // 10 ngày

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.membershipStatus").value("FROZEN"));

        // Kiểm tra check-in F4 bị từ chối 422
        mvc.perform(post("/api/v1/checkins")
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15d@gym.vn", UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("memberId", memberId))))
            .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F15.2.1-05a: Kiểm lại điều kiện lúc duyệt — gói SESSION hết buổi sau khi tạo trả 422, giữ PENDING")
    void revalidatesOnApprove() throws Exception {
        Long mId = createMembership(memberId, sessionPkgId, "SESSION", cn01, "ACTIVE",
            TODAY.minusDays(5), TODAY.plusDays(30), 1, 0);
        Long freezeId = createPendingFreeze(mId, TODAY.plusDays(1), TODAY.plusDays(10));

        // Hội viên dùng hết buổi trước khi quản lý duyệt
        jdbc.update("UPDATE memberships SET remaining_sessions = 0 WHERE id = ?", mId);

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isUnprocessableEntity());

        String fStatus = jdbc.queryForObject("SELECT status FROM membership_freezes WHERE id = ?", String.class, freezeId);
        assertThat(fStatus).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("TC-F15.2.1-06a: Quản lý từ chối yêu cầu bảo lưu trả 200, REJECTED, gói và freeze_count không đổi")
    void rejectFreezeRequest() throws Exception {
        LocalDate end = TODAY.plusDays(30);
        Long mId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE", TODAY.minusDays(5), end, null, 0);
        Long freezeId = createPendingFreeze(mId, TODAY.plusDays(1), TODAY.plusDays(10));

        mvc.perform(post("/api/v1/membership-freezes/{id}/reject", freezeId)
                .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(freezeId))
            .andExpect(jsonPath("$.status").value("REJECTED"))
            .andExpect(jsonPath("$.approvedBy").value(managerCn1Id))
            .andExpect(jsonPath("$.membershipStatus").doesNotExist());

        Integer freezeCount = jdbc.queryForObject("SELECT freeze_count FROM memberships WHERE id = ?", Integer.class, mId);
        LocalDate afterEnd = jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, mId);
        assertThat(freezeCount).isZero();
        assertThat(afterEnd).isEqualTo(end);

        var rejectAudit = jdbc.queryForMap("""
            SELECT old_value::text AS old_val, new_value::text AS new_val FROM audit_logs
            WHERE entity = 'membership_freezes' AND entity_id = ? AND action = 'REJECT'
            """, freezeId);
        assertThat(rejectAudit.get("old_val").toString()).contains(end.toString());
        assertThat(rejectAudit.get("new_val").toString()).contains(end.toString());
    }

    @Test
    @DisplayName("TC-F15.2.1-07a: Không duyệt hoặc từ chối yêu cầu đã xử lý (409)")
    void cannotDecideTwice() throws Exception {
        Long mId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE", TODAY.minusDays(5), TODAY.plusDays(30), null, 0);
        Long freezeId = createPendingFreeze(mId, TODAY.plusDays(1), TODAY.plusDays(10));
        String auth = JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER);

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                .header(HttpHeaders.AUTHORIZATION, auth))
            .andExpect(status().isOk());

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                .header(HttpHeaders.AUTHORIZATION, auth))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F15.2.1-08a: Lễ tân không được duyệt/từ chối (403); quản lý chi nhánh khác trả 404; chủ chuỗi duyệt được")
    void approveRejectAuthorization() throws Exception {
        Long mId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE", TODAY.minusDays(5), TODAY.plusDays(30), null, 0);
        Long freezeId = createPendingFreeze(mId, TODAY.plusDays(1), TODAY.plusDays(10));

        // Lễ tân -> 403
        String ltAuth = JwtTestSupport.bearerToken(receptionistCn1Id, "lt1.f15d@gym.vn", UserRole.RECEPTIONIST);
        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId).header(HttpHeaders.AUTHORIZATION, ltAuth))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/membership-freezes/{id}/reject", freezeId).header(HttpHeaders.AUTHORIZATION, ltAuth))
            .andExpect(status().isForbidden());

        // Quản lý CN02 -> 404
        String ql2Auth = JwtTestSupport.bearerToken(managerCn2Id, "ql2.f15d@gym.vn", UserRole.BRANCH_MANAGER);
        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId).header(HttpHeaders.AUTHORIZATION, ql2Auth))
            .andExpect(status().isNotFound());

        // Chủ chuỗi -> 200
        String ownerAuth = JwtTestSupport.bearerToken(ownerId, "owner.f15d@gym.vn", UserRole.SUPER_ADMIN);
        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId).header(HttpHeaders.AUTHORIZATION, ownerAuth))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F15.2.1-09a: Duyệt hoặc từ chối ghi audit_logs với giá trị cũ/mới của end_date và status")
    void auditLogRecordedOnApproveAndReject() throws Exception {
        Long mId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE", TODAY.minusDays(5), TODAY.plusDays(30), null, 0);
        Long f1 = createPendingFreeze(mId, TODAY.plusDays(1), TODAY.plusDays(7));
        String auth = JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15d@gym.vn", UserRole.BRANCH_MANAGER);

        mvc.perform(post("/api/v1/membership-freezes/{id}/approve", f1).header(HttpHeaders.AUTHORIZATION, auth))
            .andExpect(status().isOk());

        Integer approveLogs = jdbc.queryForObject("""
            SELECT COUNT(*) FROM audit_logs
            WHERE entity = 'membership_freezes' AND entity_id = ? AND action = 'APPROVE'
            """, Integer.class, f1);
        assertThat(approveLogs).isEqualTo(1);

        Long f2 = createPendingFreeze(mId, TODAY.plusDays(15), TODAY.plusDays(21));
        mvc.perform(post("/api/v1/membership-freezes/{id}/reject", f2).header(HttpHeaders.AUTHORIZATION, auth))
            .andExpect(status().isOk());

        Integer rejectLogs = jdbc.queryForObject("""
            SELECT COUNT(*) FROM audit_logs
            WHERE entity = 'membership_freezes' AND entity_id = ? AND action = 'REJECT'
            """, Integer.class, f2);
        assertThat(rejectLogs).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F15.2.1-10a: T049/T050 — Không đặt lớp (F8) hoặc buổi PT (F9) vào ngày nằm trong kỳ bảo lưu APPROVED; ngày ngoài kỳ đặt được")
    void blocksBookingInsideApprovedFreezePeriod() throws Exception {
        LocalDate freezeFrom = LocalDate.of(2026, 12, 10);
        LocalDate freezeTo = LocalDate.of(2026, 12, 24);

        // 1. Gói TIME có bảo lưu APPROVED từ 10/12 đến 24/12
        Long timeMId = createMembership(memberId, timePkgId, "TIME", cn01, "ACTIVE",
            TODAY.minusDays(10), LocalDate.of(2027, 2, 1), null, 1);
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, approved_by, from_date, to_date, status, decided_at)
            VALUES (?, ?, ?, ?, ?, 'APPROVED', now())
            """, timeMId, receptionistCn1Id, managerCn1Id, freezeFrom, freezeTo);

        // Tạo 2 buổi lớp học nhóm: ngày 12/12 (trong kỳ bảo lưu) và ngày 25/12 (ngoài kỳ)
        Long roomId = jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, capacity) VALUES (?, 'Phòng F15D', 20) RETURNING id", Long.class, cn01);
        Long classTypeId = jdbc.queryForObject(
            "INSERT INTO class_types (name) VALUES ('Yoga F15D') RETURNING id", Long.class);
        Long scheduleId = jdbc.queryForObject("""
            INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week, start_time, end_time, capacity, valid_from)
            VALUES (?, ?, ?, ?, 6, '08:00', '09:00', 20, ?) RETURNING id
            """, Long.class, cn01, classTypeId, trainerStaffId, roomId, TODAY);

        OffsetDateTime clsInFreezeStart = LocalDate.of(2026, 12, 12).atTime(8, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        Long sessionInFreeze = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, branch_id, trainer_id, room_id, class_type_id, occurrence_date, start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 20, 'SCHEDULED') RETURNING id
            """, Long.class, scheduleId, cn01, trainerStaffId, roomId, classTypeId,
            LocalDate.of(2026, 12, 12), clsInFreezeStart, clsInFreezeStart.plusHours(1));

        OffsetDateTime clsAfterFreezeStart = LocalDate.of(2026, 12, 25).atTime(8, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        Long sessionAfterFreeze = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, branch_id, trainer_id, room_id, class_type_id, occurrence_date, start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, 20, 'SCHEDULED') RETURNING id
            """, Long.class, scheduleId, cn01, trainerStaffId, roomId, classTypeId,
            LocalDate.of(2026, 12, 25), clsAfterFreezeStart, clsAfterFreezeStart.plusHours(1));

        String memberAuth = JwtTestSupport.bearerToken(memberUserId, "hv1.f15d@gym.vn", UserRole.MEMBER);

        // Đặt lớp ngày 12/12 -> 422
        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", sessionInFreeze)
                .header(HttpHeaders.AUTHORIZATION, memberAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("memberId", memberId))))
            .andExpect(status().isUnprocessableEntity());

        // Đặt lớp ngày 25/12 (trong cửa sổ đặt chỗ 30 ngày) -> 201 (tăng BOOKING_WINDOW_DAYS để thử ngày 25/12 từ 05/12)
        jdbc.update("UPDATE system_configs SET config_value = '30' WHERE config_key = 'BOOKING_WINDOW_DAYS'");
        mvc.perform(post("/api/v1/class-sessions/{id}/bookings", sessionAfterFreeze)
                .header(HttpHeaders.AUTHORIZATION, memberAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("memberId", memberId))))
            .andExpect(status().isCreated());

        // 2. Gói PT có bảo lưu APPROVED từ 10/12 đến 24/12
        Long ptMId = createMembership(memberId, ptPkgId, "PT", cn01, "ACTIVE",
            TODAY.minusDays(10), LocalDate.of(2027, 2, 1), 5, 1);
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, approved_by, from_date, to_date, status, decided_at)
            VALUES (?, ?, ?, ?, ?, 'APPROVED', now())
            """, ptMId, receptionistCn1Id, managerCn1Id, freezeFrom, freezeTo);

        // Khai báo lịch rảnh HLV cho Thứ 7 (12/12 = day_of_week 6) và Thứ 6 (25/12 = day_of_week 5)
        jdbc.update("""
            INSERT INTO trainer_availabilities (trainer_id, branch_id, day_of_week, start_time, end_time)
            VALUES (?, ?, 6, '09:00', '12:00'), (?, ?, 5, '09:00', '12:00')
            """, trainerStaffId, cn01, trainerStaffId, cn01);

        OffsetDateTime ptInFreeze = LocalDate.of(2026, 12, 12).atTime(10, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        mvc.perform(post("/api/v1/pt-sessions")
                .header(HttpHeaders.AUTHORIZATION, memberAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "trainerId", trainerStaffId,
                    "startAt", ptInFreeze.toString()
                ))))
            .andExpect(status().isUnprocessableEntity());

        OffsetDateTime ptAfterFreeze = LocalDate.of(2026, 12, 25).atTime(10, 0)
            .atZone(ZoneOffset.ofHours(7)).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
        mvc.perform(post("/api/v1/pt-sessions")
                .header(HttpHeaders.AUTHORIZATION, memberAuth)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of(
                    "trainerId", trainerStaffId,
                    "startAt", ptAfterFreeze.toString()
                ))))
            .andExpect(status().isCreated());
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private void truncateAll() {
        DatabaseCleaner.truncate(jdbc,
            "membership_freezes",
            "membership_transfers",
            "pt_sessions",
            "trainer_availabilities",
            "class_bookings",
            "class_sessions",
            "class_schedules",
            "class_types",
            "rooms",
            "checkins",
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

    private Long createStaff(Long userId, Long branchId, String fullName) {
        return jdbc.queryForObject(
            "INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?) RETURNING id",
            Long.class, userId, branchId, "NV" + userId, fullName);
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

    private Long createPendingFreeze(Long membershipId, LocalDate fromDate, LocalDate toDate) {
        return jdbc.queryForObject("""
            INSERT INTO membership_freezes (membership_id, requested_by, from_date, to_date, status)
            VALUES (?, ?, ?, ?, 'PENDING') RETURNING id
            """, Long.class, membershipId, receptionistCn1Id, fromDate, toDate);
    }
}
