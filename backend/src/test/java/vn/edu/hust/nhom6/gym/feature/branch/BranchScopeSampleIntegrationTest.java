package vn.edu.hust.nhom6.gym.feature.branch;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử phân quyền mẫu theo chi nhánh trên các API đại diện (F18 T026, US-F18.5.1, AC-F18.5.1-01 đến -06).
 * Phần CC lọc danh sách hội viên (TC-F18.5.1-03b) thuộc T045 (issue F2).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BranchScopeSampleIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long owner;
    Long managerCn01;
    Long managerCn02;
    Long receptionistCn01;
    Long receptionistCn02;
    Long memberCn01;
    Long memberCn02;
    Long invCn01;
    Long invCn02;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE checkins RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");

        owner = sale.staff("cc.sc@example.com", UserRole.SUPER_ADMIN, null);
        managerCn01 = sale.staff("ql.cn01.sc@example.com", UserRole.BRANCH_MANAGER, sale.cn01);
        managerCn02 = sale.staff("ql.cn02.sc@example.com", UserRole.BRANCH_MANAGER, sale.cn02);
        receptionistCn01 = sale.staff("lt.cn01.sc@example.com", UserRole.RECEPTIONIST, sale.cn01);
        receptionistCn02 = sale.staff("lt.cn02.sc@example.com", UserRole.RECEPTIONIST, sale.cn02);

        memberCn01 = sale.member("HV818501", "0988180501", sale.cn01, "ACTIVE");
        memberCn02 = sale.member("HV818502", "0988180502", sale.cn02, "ACTIVE");

        invCn01 = jdbc.queryForObject("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status)
            VALUES ('HDSC01', ?, ?, ?, 'COUNTER', 500000, 500000, 'PENDING') RETURNING id""",
            Long.class, sale.cn01, memberCn01, receptionistCn01);
        invCn02 = jdbc.queryForObject("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status)
            VALUES ('HDSC02', ?, ?, ?, 'COUNTER', 600000, 600000, 'PENDING') RETURNING id""",
            Long.class, sale.cn02, memberCn02, receptionistCn02);

        Long pkg1 = sale.pkg("SC_1", "TIME", null, 500_000, sale.cn01, "ACTIVE");
        Long pkg2 = sale.pkg("SC_2", "TIME", null, 500_000, sale.cn02, "ACTIVE");
        Long ms1 = sale.membership(memberCn01, pkg1, "TIME", sale.cn01, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);
        Long ms2 = sale.membership(memberCn02, pkg2, "TIME", sale.cn02, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);

        var checkinTime = LocalDateTime.of(2026, 12, 5, 9, 0).atZone(VnTime.ZONE).toOffsetDateTime();
        jdbc.update("""
            INSERT INTO checkins (member_id, membership_id, branch_id, created_by, method, checkin_date,
                                  checked_in_at, session_deducted)
            VALUES (?, ?, ?, ?, 'MANUAL', '2026-12-05', ?, false)""",
            memberCn01, ms1, sale.cn01, receptionistCn01, checkinTime);
        jdbc.update("""
            INSERT INTO checkins (member_id, membership_id, branch_id, created_by, method, checkin_date,
                                  checked_in_at, session_deducted)
            VALUES (?, ?, ?, ?, 'MANUAL', '2026-12-05', ?, false)""",
            memberCn02, ms2, sale.cn02, receptionistCn02, checkinTime);
    }

    @Test
    @DisplayName("TC-F18.5.1-01a: lễ tân CN02 gọi GET /invoices và GET /checkins (kể cả khi gửi branchId=CN01) chỉ nhận dữ liệu CN02")
    void branchStaffListsOnlyOwnBranchData() throws Exception {
        mvc.perform(get("/api/v1/invoices").with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("HDSC02"));

        mvc.perform(get("/api/v1/invoices").param("branchId", String.valueOf(sale.cn01))
                .with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("HDSC02"));

        mvc.perform(get("/api/v1/checkins").param("branchId", String.valueOf(sale.cn01))
                .with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].memberId").value(memberCn02));
    }

    @Test
    @DisplayName("TC-F18.5.1-02a: quản lý CN02 xem, sửa hồ sơ và xem, hủy hóa đơn của CN01 → 404 theo SRS F2, F5")
    void crossBranchReadOrWriteByIdRejected() throws Exception {
        mvc.perform(get("/api/v1/members/{id}", memberCn01)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/members/{id}", memberCn01)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName":"Đổi tên trái phép","phone":"0988180501","status":"ACTIVE"}"""))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/invoices/{id}", invCn01)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/invoices/{id}/cancel", invCn01)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F18.5.1-03a: chủ chuỗi gọi GET /invoices với branchId=CN02 chỉ thấy CN02, không gửi branchId thấy cả hai chi nhánh")
    void superAdminFiltersInvoicesByBranchOrAll() throws Exception {
        mvc.perform(get("/api/v1/invoices").param("branchId", String.valueOf(sale.cn02))
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[*].code", contains("HDSC02")));

        mvc.perform(get("/api/v1/invoices").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(2)))
            .andExpect(jsonPath("$.content[*].code", containsInAnyOrder("HDSC01", "HDSC02")));
    }

    @Test
    @DisplayName("TC-F18.5.1-04a: chủ chuỗi gọi dashboard với branchId không tồn tại → 404, thiếu branchId → 400")
    void superAdminDashboardMissingOrUnknownBranch() throws Exception {
        mvc.perform(get("/api/v1/dashboard/stats").param("branchId", "999999")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/dashboard/stats")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F18.5.1-05a: gói toàn chuỗi của hội viên CN01 thuộc chi nhánh gốc CN01: quản lý CN01 thấy, quản lý CN02 nhận 404")
    void chainMembershipScopedToMemberHomeBranch() throws Exception {
        Long chainPkg = sale.pkg("SC_TC", "TIME", null, 900_000, null, "ACTIVE");
        sale.membership(memberCn01, chainPkg, "TIME", null, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);

        mvc.perform(get("/api/v1/memberships").param("memberId", String.valueOf(memberCn01))
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));

        mvc.perform(get("/api/v1/memberships").param("memberId", String.valueOf(memberCn01))
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F18.5.1-06a: hội viên A gọi GET /members/{B} → 404, không lộ hồ sơ hội viên khác")
    void memberCannotReadOtherMember() throws Exception {
        Long userA = sale.staff("hva.sc@example.com", UserRole.MEMBER, null);
        jdbc.update("UPDATE members SET user_id = ? WHERE id = ?", userA, memberCn01);

        mvc.perform(get("/api/v1/members/{id}", memberCn02)
                .with(sale.bearer(userA, UserRole.MEMBER)))
            .andExpect(status().isNotFound());
    }
}
