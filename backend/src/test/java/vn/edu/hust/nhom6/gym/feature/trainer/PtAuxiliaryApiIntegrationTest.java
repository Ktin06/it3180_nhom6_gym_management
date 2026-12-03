package vn.edu.hust.nhom6.gym.feature.trainer;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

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
import vn.edu.hust.nhom6.gym.feature.trainer.PtSessionFixtures.Account;
import vn.edu.hust.nhom6.gym.feature.trainer.PtSessionFixtures.Trainer;

/**
 * Kiểm thử tích hợp 4 API phụ trợ giao diện F9 (S3-44a #347):
 * <ul>
 *   <li>{@code GET /api/v1/trainers?branchId=} (AC-F9.2.1-13, AC-F9.2.1-14)</li>
 *   <li>{@code GET /api/v1/members/me/pt-sessions?from=&to=} (AC-F9.7.1-12)</li>
 *   <li>{@code GET /api/v1/members/{id}/pt-sessions?from=&to=} (AC-F9.7.1-13)</li>
 *   <li>{@code GET /api/v1/pt-sessions/overdue} (AC-F9.3.1-11, AC-F9.3.1-12)</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PtAuxiliaryApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    PtSessionFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 11, 4, 8, 0));
        f = new PtSessionFixtures(jdbc, tokens);
        f.reset();
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE id = ?", f.cn02);
    }

    private void updateStaffMeta(Long staffId, String staffCode, String fullName, String specialties, String status) {
        jdbc.update("UPDATE staff SET staff_code = ?, full_name = ?, specialties = ?, status = ? WHERE id = ?",
            staffCode, fullName, specialties, status, staffId);
    }

    private Long ptSessionAtBranch(Long trainerId, Long memberId, Long membershipId, Long branchId,
            LocalDateTime vnStart, String status) {
        var start = PtSessionFixtures.vn(vnStart);
        return jdbc.queryForObject("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status,
                                     commission_amount, cancelled_at, note)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""",
            Long.class, trainerId, memberId, membershipId, branchId, start, start.plusMinutes(60), status,
            "DONE".equals(status) ? 100_000 : null, "CANCELLED".equals(status) ? start : null, "Ghi chú");
    }

    // ---------------------------------------------------------------------------------------------------------------
    // 1. GET /api/v1/trainers?branchId= (AC-F9.2.1-13, AC-F9.2.1-14)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("TC-F9.2.1-13a: hội viên xem danh sách PT đang hoạt động mặc định theo chi nhánh gốc và lọc được theo branchId; loại PT INACTIVE, tài khoản DISABLED, vai trò khác, chi nhánh INACTIVE")
    void memberListsActiveTrainers() throws Exception {
        Account member = f.account(f.cn01, "ACTIVE");
        Trainer ptB = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(ptB.staffId(), "PT001", "Trần Bình", "Tăng cơ", "ACTIVE");
        Trainer ptA = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(ptA.staffId(), "PT002", "Lê An", "Giảm mỡ", "ACTIVE");
        Trainer ptInactive = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(ptInactive.staffId(), "PT003", "Phạm Nghỉ", "Yoga", "INACTIVE");
        Trainer ptDisabledUser = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(ptDisabledUser.staffId(), "PT004", "Đỗ Khóa", "Cardio", "ACTIVE");
        jdbc.update("UPDATE users SET status = 'DISABLED' WHERE id = ?", ptDisabledUser.userId());
        f.staffUser(UserRole.RECEPTIONIST, f.cn01);
        Trainer ptCn02 = f.trainerWithoutAvailability(f.cn02);
        updateStaffMeta(ptCn02.staffId(), "PT005", "Nguyễn Chi Nhánh 2", "Calisthenics", "ACTIVE");

        // Không truyền branchId -> mặc định chi nhánh gốc CN01, sắp theo tên
        mvc.perform(get("/api/v1/trainers").with(f.bearer(member.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].id").value(ptA.staffId()))
            .andExpect(jsonPath("$[0].staffCode").value("PT002"))
            .andExpect(jsonPath("$[0].fullName").value("Lê An"))
            .andExpect(jsonPath("$[0].specialties").value("Giảm mỡ"))
            .andExpect(jsonPath("$[0].branchId").value(f.cn01))
            .andExpect(jsonPath("$[1].id").value(ptB.staffId()))
            .andExpect(jsonPath("$[1].staffCode").value("PT001"))
            .andExpect(jsonPath("$[1].fullName").value("Trần Bình"))
            .andExpect(jsonPath("$[1].specialties").value("Tăng cơ"));

        // Lọc theo branchId=CN02
        mvc.perform(get("/api/v1/trainers").param("branchId", String.valueOf(f.cn02))
                .with(f.bearer(member.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(ptCn02.staffId()))
            .andExpect(jsonPath("$[0].staffCode").value("PT005"))
            .andExpect(jsonPath("$[0].branchId").value(f.cn02));

        // Chi nhánh CN02 chuyển INACTIVE -> không trả PT của chi nhánh ngừng hoạt động
        jdbc.update("UPDATE branches SET status = 'INACTIVE' WHERE id = ?", f.cn02);
        try {
            mvc.perform(get("/api/v1/trainers").param("branchId", String.valueOf(f.cn02))
                    .with(f.bearer(member.userId(), UserRole.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
        } finally {
            jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE id = ?", f.cn02);
        }
    }

    @Test
    @DisplayName("TC-F9.2.1-13b: quản lý chi nhánh luôn chỉ nhận PT đang hoạt động của chi nhánh mình, bỏ qua branchId gửi lên")
    void branchManagerListsOwnBranchTrainersOnly() throws Exception {
        Long managerCn01 = f.staffUser(UserRole.BRANCH_MANAGER, f.cn01);
        Trainer pt1 = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(pt1.staffId(), "PT010", "Hoàng Hòa", "Boxing", "ACTIVE");
        Trainer pt2 = f.trainerWithoutAvailability(f.cn02);
        updateStaffMeta(pt2.staffId(), "PT020", "Vũ Nam", "Yoga", "ACTIVE");

        mvc.perform(get("/api/v1/trainers").param("branchId", String.valueOf(f.cn02))
                .with(f.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(pt1.staffId()))
            .andExpect(jsonPath("$[0].branchId").value(f.cn01));
    }

    @Test
    @DisplayName("TC-F9.2.1-13c: chủ chuỗi xem được PT toàn chuỗi khi bỏ trống branchId và lọc đúng khi truyền branchId")
    void superAdminListsAllOrFilteredTrainers() throws Exception {
        Long owner = f.staffUser(UserRole.SUPER_ADMIN, null);
        Trainer pt1 = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(pt1.staffId(), "PT011", "An CN1", "Gym", "ACTIVE");
        Trainer pt2 = f.trainerWithoutAvailability(f.cn02);
        updateStaffMeta(pt2.staffId(), "PT012", "Bình CN2", "Yoga", "ACTIVE");

        mvc.perform(get("/api/v1/trainers").with(f.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", contains(pt1.staffId().intValue(), pt2.staffId().intValue())));

        mvc.perform(get("/api/v1/trainers").param("branchId", String.valueOf(f.cn02))
                .with(f.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(pt2.staffId()));
    }

    @Test
    @DisplayName("TC-F9.2.1-14a: GET /api/v1/trainers thiếu token → 401; lễ tân và huấn luyện viên → 403")
    void trainersEndpointRejectsUnauthorizedRoles() throws Exception {
        Long receptionist = f.staffUser(UserRole.RECEPTIONIST, f.cn01);
        Trainer trainer = f.trainerWithoutAvailability(f.cn01);

        mvc.perform(get("/api/v1/trainers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/trainers").with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/trainers").with(f.bearer(trainer.userId(), UserRole.TRAINER)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F9.2.1-14b: GET /api/v1/trainers với branchId không dương hoặc sai kiểu → 400")
    void trainersEndpointValidatesBranchId() throws Exception {
        Account member = f.account(f.cn01, "ACTIVE");

        mvc.perform(get("/api/v1/trainers").param("branchId", "0").with(f.bearer(member.userId(), UserRole.MEMBER)))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/trainers").param("branchId", "abc").with(f.bearer(member.userId(), UserRole.MEMBER)))
            .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // 2. GET /api/v1/members/me/pt-sessions?from=&to= (AC-F9.7.1-12)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("TC-F9.7.1-12a: hội viên xem buổi PT của chính mình (lấy từ token) có và không lọc khoảng ngày Việt Nam; không lộ buổi người khác")
    void memberListsOwnPtSessionsWithOptionalDateRange() throws Exception {
        Trainer pt = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(pt.staffId(), "PT099", "PT Hòa", "Tăng cơ", "ACTIVE");
        Account an = f.ptMember(10);
        Account binh = f.ptMember(10);
        Long pkgAn = f.ptMembershipOf(an.memberId());
        Long pkgBinh = f.ptMembershipOf(binh.memberId());

        // 01/11 00:30 giờ VN = 31/10 17:30 UTC (kiểm biên múi giờ VN)
        Long s1 = f.ptSession(pt.staffId(), an.memberId(), pkgAn, LocalDateTime.of(2026, 11, 1, 0, 30), "DONE");
        Long s2 = f.ptSession(pt.staffId(), an.memberId(), pkgAn, LocalDateTime.of(2026, 11, 5, 19, 0), "BOOKED");
        Long s3 = f.ptSession(pt.staffId(), an.memberId(), pkgAn, LocalDateTime.of(2026, 11, 10, 9, 0), "CANCELLED");
        f.ptSession(pt.staffId(), binh.memberId(), pkgBinh, LocalDateTime.of(2026, 11, 5, 10, 0), "BOOKED");

        // Không truyền from/to -> trả tất cả buổi của An, không có buổi của Bình
        mvc.perform(get("/api/v1/members/me/pt-sessions").with(f.bearer(an.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[*].id", contains(s3.intValue(), s2.intValue(), s1.intValue())))
            .andExpect(jsonPath("$[1].trainerId").value(pt.staffId()))
            .andExpect(jsonPath("$[1].trainerCode").value("PT099"))
            .andExpect(jsonPath("$[1].trainerName").value("PT Hòa"))
            .andExpect(jsonPath("$[1].memberId").value(an.memberId()))
            .andExpect(jsonPath("$[1].status").value("BOOKED"));

        // Lọc theo khoảng ngày VN [2026-11-01, 2026-11-05] gồm cả s1 (00:30 VN) và s2 (19:00 VN), loại s3
        mvc.perform(get("/api/v1/members/me/pt-sessions")
                .param("from", "2026-11-01")
                .param("to", "2026-11-05")
                .with(f.bearer(an.userId(), UserRole.MEMBER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].id", contains(s2.intValue(), s1.intValue())));
    }

    @Test
    @DisplayName("TC-F9.7.1-12b: GET /api/v1/members/me/pt-sessions với from sau to hoặc ngày sai định dạng → 400")
    void memberPtSessionsValidatesDateRange() throws Exception {
        Account an = f.ptMember(10);

        mvc.perform(get("/api/v1/members/me/pt-sessions")
                .param("from", "2026-11-10")
                .param("to", "2026-11-05")
                .with(f.bearer(an.userId(), UserRole.MEMBER)))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/members/me/pt-sessions")
                .param("from", "05-11-2026")
                .with(f.bearer(an.userId(), UserRole.MEMBER)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F9.7.1-12c: GET /api/v1/members/me/pt-sessions thiếu token → 401; vai trò không phải MEMBER → 403")
    void memberPtSessionsRejectsNonMembers() throws Exception {
        Long receptionist = f.staffUser(UserRole.RECEPTIONIST, f.cn01);
        Long manager = f.staffUser(UserRole.BRANCH_MANAGER, f.cn01);
        Trainer trainer = f.trainerWithoutAvailability(f.cn01);
        Long owner = f.staffUser(UserRole.SUPER_ADMIN, null);

        mvc.perform(get("/api/v1/members/me/pt-sessions")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/members/me/pt-sessions").with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/members/me/pt-sessions").with(f.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/members/me/pt-sessions").with(f.bearer(trainer.userId(), UserRole.TRAINER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/members/me/pt-sessions").with(f.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // 3. GET /api/v1/members/{id}/pt-sessions?from=&to= (AC-F9.7.1-13)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("TC-F9.7.1-13a: lễ tân và quản lý chi nhánh xem buổi PT của hội viên trong chi nhánh mình")
    void staffListsMemberPtSessionsInBranch() throws Exception {
        Long receptionist = f.staffUser(UserRole.RECEPTIONIST, f.cn01);
        Long manager = f.staffUser(UserRole.BRANCH_MANAGER, f.cn01);
        Trainer pt = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(pt.staffId(), "PT050", "PT Minh", "Gym", "ACTIVE");
        Account an = f.ptMember(10);
        Long pkgAn = f.ptMembershipOf(an.memberId());
        Long s1 = f.ptSession(pt.staffId(), an.memberId(), pkgAn, LocalDateTime.of(2026, 11, 3, 18, 0), "BOOKED");
        Long s2 = f.ptSession(pt.staffId(), an.memberId(), pkgAn, LocalDateTime.of(2026, 11, 6, 9, 0), "BOOKED");

        mvc.perform(get("/api/v1/members/{id}/pt-sessions", an.memberId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].id", contains(s2.intValue(), s1.intValue())))
            .andExpect(jsonPath("$[0].trainerCode").value("PT050"))
            .andExpect(jsonPath("$[0].memberId").value(an.memberId()));

        mvc.perform(get("/api/v1/members/{id}/pt-sessions", an.memberId())
                .param("from", "2026-11-05")
                .param("to", "2026-11-07")
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(s2));
    }

    @Test
    @DisplayName("TC-F9.7.1-13b: nhân viên xem hội viên chi nhánh khác, không tồn tại hoặc đã xóa mềm → 404; id <= 0 hoặc from > to → 400")
    void staffMemberPtSessionsChecksBranchAndValidation() throws Exception {
        Long receptionist = f.staffUser(UserRole.RECEPTIONIST, f.cn01);
        Account memberCn02 = f.account(f.cn02, "ACTIVE");
        Account deletedMember = f.account(f.cn01, "ACTIVE");
        jdbc.update("UPDATE members SET deleted_at = now() WHERE id = ?", deletedMember.memberId());

        mvc.perform(get("/api/v1/members/{id}/pt-sessions", memberCn02.memberId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", deletedMember.memberId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", 999_999L)
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isNotFound());

        Account memberCn01 = f.account(f.cn01, "ACTIVE");
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", 0L)
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", memberCn01.memberId())
                .param("from", "2026-11-10")
                .param("to", "2026-11-01")
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F9.7.1-13c: GET /api/v1/members/{id}/pt-sessions thiếu token → 401; hội viên, PT, chủ chuỗi → 403")
    void staffMemberPtSessionsRejectsUnauthorizedRoles() throws Exception {
        Account member = f.account(f.cn01, "ACTIVE");
        Trainer trainer = f.trainerWithoutAvailability(f.cn01);
        Long owner = f.staffUser(UserRole.SUPER_ADMIN, null);

        mvc.perform(get("/api/v1/members/{id}/pt-sessions", member.memberId()))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", member.memberId())
                .with(f.bearer(member.userId(), UserRole.MEMBER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", member.memberId())
                .with(f.bearer(trainer.userId(), UserRole.TRAINER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/members/{id}/pt-sessions", member.memberId())
                .with(f.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------------------------------------------------
    // 4. GET /api/v1/pt-sessions/overdue (AC-F9.3.1-11, AC-F9.3.1-12)
    // ---------------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("TC-F9.3.1-11a: quản lý chi nhánh xem buổi PT quá hạn (BOOKED, ngày tập VN đã qua 23:59), sắp tăng dần, chỉ chi nhánh mình")
    void managerListsOverdueUnconfirmedPtSessions() throws Exception {
        // Đúng 00:00 ngày 04/11/2026 giờ VN: mọi buổi ngày 03/11 trở về trước đều đã quá hạn 23:59
        clock.setVn(LocalDateTime.of(2026, 11, 4, 0, 0));
        Long managerCn01 = f.staffUser(UserRole.BRANCH_MANAGER, f.cn01);
        Trainer ptCn01 = f.trainerWithoutAvailability(f.cn01);
        updateStaffMeta(ptCn01.staffId(), "PT101", "PT CN1", "Gym", "ACTIVE");
        Trainer ptCn02 = f.trainerWithoutAvailability(f.cn02);
        updateStaffMeta(ptCn02.staffId(), "PT102", "PT CN2", "Gym", "ACTIVE");

        Account m1 = f.ptMember(10);
        Long pkg1 = f.ptMembershipOf(m1.memberId());
        Account m2 = f.account(f.cn02, "ACTIVE");
        Long pkg2 = f.membership(m2.memberId(), "PT", f.cn02, "ACTIVE", LocalDate.of(2026, 11, 1),
            LocalDate.of(2026, 12, 31), 10);

        // Quá hạn CN01: 02/11 10:00 VN và 03/11 23:00 VN (biên sát 23:59)
        Long overdueOlder = ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 2, 10, 0), "BOOKED");
        Long overdueLateYesterday = ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 3, 23, 0), "BOOKED");
        // Không quá hạn / không phải BOOKED / chi nhánh khác
        ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 4, 0, 0), "BOOKED");
        ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 3, 9, 0), "DONE");
        ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 3, 11, 0), "CANCELLED");
        ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 3, 14, 0), "NO_SHOW");
        ptSessionAtBranch(ptCn02.staffId(), m2.memberId(), pkg2, f.cn02,
            LocalDateTime.of(2026, 11, 3, 10, 0), "BOOKED");

        mvc.perform(get("/api/v1/pt-sessions/overdue").with(f.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].id", contains(overdueOlder.intValue(), overdueLateYesterday.intValue())))
            .andExpect(jsonPath("$[0].trainerCode").value("PT101"))
            .andExpect(jsonPath("$[0].trainerName").value("PT CN1"))
            .andExpect(jsonPath("$[0].memberId").value(m1.memberId()))
            .andExpect(jsonPath("$[0].status").value("BOOKED"));
    }

    @Test
    @DisplayName("TC-F9.3.1-11b: buổi BOOKED trong cùng ngày lúc 23:59 giờ Việt Nam chưa bị coi là quá hạn")
    void sameDaySessionBeforeMidnightIsNotOverdue() throws Exception {
        clock.setVn(LocalDateTime.of(2026, 11, 3, 23, 59));
        Long managerCn01 = f.staffUser(UserRole.BRANCH_MANAGER, f.cn01);
        Trainer ptCn01 = f.trainerWithoutAvailability(f.cn01);
        Account m1 = f.ptMember(10);
        Long pkg1 = f.ptMembershipOf(m1.memberId());
        ptSessionAtBranch(ptCn01.staffId(), m1.memberId(), pkg1, f.cn01,
            LocalDateTime.of(2026, 11, 3, 8, 0), "BOOKED");

        mvc.perform(get("/api/v1/pt-sessions/overdue").with(f.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", empty()));
    }

    @Test
    @DisplayName("TC-F9.3.1-12a: GET /api/v1/pt-sessions/overdue chỉ mở cho BRANCH_MANAGER; thiếu token → 401; vai trò khác → 403")
    void overdueEndpointRestrictsToBranchManager() throws Exception {
        Account member = f.account(f.cn01, "ACTIVE");
        Long receptionist = f.staffUser(UserRole.RECEPTIONIST, f.cn01);
        Trainer trainer = f.trainerWithoutAvailability(f.cn01);
        Long owner = f.staffUser(UserRole.SUPER_ADMIN, null);

        mvc.perform(get("/api/v1/pt-sessions/overdue")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/pt-sessions/overdue").with(f.bearer(member.userId(), UserRole.MEMBER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pt-sessions/overdue").with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pt-sessions/overdue").with(f.bearer(trainer.userId(), UserRole.TRAINER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pt-sessions/overdue").with(f.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isForbidden());
    }
}
