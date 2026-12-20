package vn.edu.hust.nhom6.gym.feature.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures.StaffAccount;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử bổ sung S3-55 (#352): phủ các khoảng trống phân quyền chi nhánh trên F1–F19
 * (BR-F18-03 E2E cho chi nhánh INACTIVE, giả mạo branchId trên F6/F11/F12/F15,
 * chéo chi nhánh F11/F14/F15, và 12 API F13 + bất biến payrolls.branch_id theo T063).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BranchAuthorizationMatrixIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired VnTime vnTime;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JsonMapper jsonMapper;

    SaleFixtures sale;
    HrFixtures hr;
    Long owner;
    Long managerCn01;
    Long managerCn02;
    Long receptionistCn01;
    Long memberCn01;
    Long memberCn02;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        truncateAll();
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        hr = new HrFixtures(jdbc, tokens);
        hr.cn01 = sale.cn01;
        hr.cn02 = sale.cn02;
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");

        owner = sale.staff("cc.s355@example.com", UserRole.SUPER_ADMIN, null);
        managerCn01 = sale.staff("ql1.s355@example.com", UserRole.BRANCH_MANAGER, sale.cn01);
        managerCn02 = sale.staff("ql2.s355@example.com", UserRole.BRANCH_MANAGER, sale.cn02);
        receptionistCn01 = sale.staff("lt1.s355@example.com", UserRole.RECEPTIONIST, sale.cn01);

        memberCn01 = sale.member("HV355001", "0983550001", sale.cn01, "ACTIVE");
        memberCn02 = sale.member("HV355002", "0983550002", sale.cn02, "ACTIVE");
    }

    @AfterEach
    void tearDown() {
        truncateAll();
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
    }

    private void truncateAll() {
        DatabaseCleaner.truncate(
            jdbc,
            "audit_logs",
            "maintenance_logs",
            "equipment",
            "rooms",
            "stock_movements",
            "inventories",
            "products",
            "membership_freezes",
            "membership_transfers",
            "checkins",
            "shifts",
            "attendances",
            "payrolls",
            "pt_sessions",
            "promotions");
    }

    @Test
    @DisplayName("S3-55 / BR-F18-03: nhân viên chi nhánh INACTIVE vẫn đăng nhập được nhưng bị 403 trên 20 API đọc đại diện F2–F18")
    void inactiveBranchStaffCanLoginButIsForbiddenAcrossBusinessApis() throws Exception {
        String email = "ql.inactive.s355@example.com";
        Long userId = jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role, status) VALUES (?, ?, 'BRANCH_MANAGER', 'ACTIVE') RETURNING id",
            Long.class, email, passwordEncoder.encode("Secret@123"));
        jdbc.update("""
            INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone, status)
            VALUES (?, ?, 'NV_INACT_355', 'QL Ngừng HĐ', '0983559999', 'ACTIVE')""",
            userId, sale.cn02);

        jdbc.update("UPDATE branches SET status = 'INACTIVE' WHERE id = ?", sale.cn02);

        String loginResponse = mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","password":"Secret@123"}""".formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn().getResponse().getContentAsString();

        JsonNode body = jsonMapper.readTree(loginResponse);
        String bearer = "Bearer " + body.get("accessToken").asString();

        String[] protectedGetUrls = {
            "/api/v1/members",
            "/api/v1/packages",
            "/api/v1/checkins",
            "/api/v1/invoices",
            "/api/v1/dashboard/stats",
            "/api/v1/class-sessions",
            "/api/v1/class-types",
            "/api/v1/pt-sessions/overdue",
            "/api/v1/equipment",
            "/api/v1/inventories",
            "/api/v1/hr/shifts?from=2026-12-01&to=2026-12-07",
            "/api/v1/hr/staff",
            "/api/v1/hr/payrolls?month=2026-11",
            "/api/v1/hr/my-shifts?from=2026-12-01&to=2026-12-07",
            "/api/v1/promotions",
            "/api/v1/membership-freezes",
            "/api/v1/membership-transfers",
            "/api/v1/reports/packages?from=2026-12-01&to=2026-12-05",
            "/api/v1/audit-logs",
            "/api/v1/branches"
        };

        for (String url : protectedGetUrls) {
            mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("S3-55 / F6: quản lý CN02 truyền branchId=CN01 bị bỏ qua trên cả 4 API dashboard")
    void dashboardEndpointsIgnoreStaffBranchIdSpoofing() throws Exception {
        Long pkg1 = sale.pkg("S355_T1", "TIME", null, 500_000, sale.cn01, "ACTIVE");
        Long ms1 = sale.membership(memberCn01, pkg1, "TIME", sale.cn01, "ACTIVE",
            LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 8), null);
        var checkinTime = LocalDateTime.of(2026, 12, 5, 8, 30).atZone(VnTime.ZONE).toOffsetDateTime();
        jdbc.update("""
            INSERT INTO checkins (member_id, membership_id, branch_id, created_by, method, checkin_date,
                                  checked_in_at, session_deducted)
            VALUES (?, ?, ?, ?, 'MANUAL', '2026-12-05', ?, false)""",
            memberCn01, ms1, sale.cn01, receptionistCn01, checkinTime);

        var ql2 = sale.bearer(managerCn02, UserRole.BRANCH_MANAGER);

        mvc.perform(get("/api/v1/dashboard/stats").param("branchId", String.valueOf(sale.cn01)).with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.todayCheckinCount").value(0));

        mvc.perform(get("/api/v1/dashboard/hourly-checkins").param("branchId", String.valueOf(sale.cn01)).with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.count > 0)]", empty()));

        mvc.perform(get("/api/v1/dashboard/expiring-memberships").param("branchId", String.valueOf(sale.cn01)).with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", empty()));

        mvc.perform(get("/api/v1/dashboard/latest-checkins").param("branchId", String.valueOf(sale.cn01)).with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", empty()));
    }

    @Test
    @DisplayName("S3-55 / F11: quản lý CN02 không thể thanh lý, lập lịch bảo trì hay xem lịch bảo trì của CN01")
    void facilityCrossBranchRetirePlanAndScheduleIsolated() throws Exception {
        Long roomCn01 = jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, type, capacity, status) VALUES (?, 'Gym CN01', 'GYM_FLOOR', 50, 'ACTIVE') RETURNING id",
            Long.class, sale.cn01);
        Long eqCn01 = jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, room_id, code, name, type, status)
            VALUES (?, ?, 'EQ-355-01', 'Máy chạy CN01', 'Cardio', 'GOOD') RETURNING id""",
            Long.class, sale.cn01, roomCn01);
        jdbc.update("""
            INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date, created_at)
            VALUES (?, ?, 'Bảo trì định kỳ CN01', 'SCHEDULED', '2026-12-10', '2026-12-05T02:00:00Z')""",
            eqCn01, managerCn01);

        var ql2 = sale.bearer(managerCn02, UserRole.BRANCH_MANAGER);

        mvc.perform(post("/api/v1/equipment/{id}/retire", eqCn01).with(ql2))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eqCn01)
                .with(ql2)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Lập lịch chéo chi nhánh","scheduledDate":"2026-12-12"}"""))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/maintenance-logs")
                .param("branchId", String.valueOf(sale.cn01))
                .with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", empty()));
    }

    @Test
    @DisplayName("S3-55 / F12: quản lý CN02 truyền branchId=CN01 vào PUT /inventories/min-quantity bị bỏ qua, chỉ sửa CN02")
    void salesMinQuantityIgnoresStaffSpoofedBranchId() throws Exception {
        Long productId = jdbc.queryForObject(
            "INSERT INTO products (sku, name, unit, price, status) VALUES ('SKU-355', 'Nước suối', 'Chai', 15000, 'ACTIVE') RETURNING id",
            Long.class);
        jdbc.update("INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) VALUES (?, ?, 50, 5, 0)",
            sale.cn01, productId);
        jdbc.update("INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) VALUES (?, ?, 30, 5, 0)",
            sale.cn02, productId);

        mvc.perform(put("/api/v1/inventories/min-quantity")
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"branchId":%d,"productId":%d,"minQuantity":20}""".formatted(sale.cn01, productId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.minQuantity").value(20));

        Integer minCn01 = jdbc.queryForObject(
            "SELECT min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
            Integer.class, sale.cn01, productId);
        Integer minCn02 = jdbc.queryForObject(
            "SELECT min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
            Integer.class, sale.cn02, productId);
        assertThat(minCn01).isEqualTo(5);
        assertThat(minCn02).isEqualTo(20);
    }

    @Test
    @DisplayName("S3-55 / F13 (T063): chuyển chi nhánh nhân viên không đổi payrolls.branch_id đã chốt, CC thiếu/sai branchId và my-shifts cô lập nhân viên")
    void hrCrossBranchAndPayrollBranchIdImmutableAfterStaffTransfer() throws Exception {
        StaffAccount hlv1 = hr.staff("hlv1.355@example.com", UserRole.TRAINER, sale.cn01,
            "NV355H1", "HLV Một", "0903551111", 6_000_000, new BigDecimal("0.1000"), "ACTIVE");
        StaffAccount hlv2 = hr.staff("hlv2.355@example.com", UserRole.TRAINER, sale.cn02,
            "NV355H2", "HLV Hai", "0903552222", 7_000_000, new BigDecimal("0.1000"), "ACTIVE");

        Long hlv1Shift = hr.shift(hlv1.staffId(), sale.cn01,
            vnTime.at(LocalDate.of(2026, 11, 10), LocalTime.of(8, 0)),
            vnTime.at(LocalDate.of(2026, 11, 10), LocalTime.of(12, 0)),
            managerCn01);
        hr.shift(hlv2.staffId(), sale.cn02,
            vnTime.at(LocalDate.of(2026, 11, 11), LocalTime.of(14, 0)),
            vnTime.at(LocalDate.of(2026, 11, 11), LocalTime.of(18, 0)),
            managerCn02);

        // 1. QL CN01 tính và chốt bảng lương 2026-11
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":\"2026-11\"}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/v1/hr/payrolls/confirm")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":\"2026-11\"}"))
            .andExpect(status().isOk());

        Long payrollBranchBefore = jdbc.queryForObject(
            "SELECT branch_id FROM payrolls WHERE staff_id = ? AND month = '2026-11'",
            Long.class, hlv1.staffId());
        assertThat(payrollBranchBefore).isEqualTo(sale.cn01);

        // 2. Chuyển chi nhánh hlv1 sang CN02 -> payrolls.branch_id đã tính phải giữ nguyên CN01
        jdbc.update("UPDATE staff SET branch_id = ? WHERE id = ?", sale.cn02, hlv1.staffId());

        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":\"2026-11\"}"))
            .andExpect(status().isOk());

        Long payrollBranchAfter = jdbc.queryForObject(
            "SELECT branch_id FROM payrolls WHERE staff_id = ? AND month = '2026-11'",
            Long.class, hlv1.staffId());
        assertThat(payrollBranchAfter).isEqualTo(sale.cn01);

        // 3. /hr/my-shifts chỉ trả ca của chính nhân viên, bỏ qua staffId truyền kèm
        mvc.perform(get("/api/v1/hr/my-shifts")
                .param("from", "2026-11-01")
                .param("to", "2026-11-30")
                .param("staffId", String.valueOf(hlv2.staffId()))
                .with(sale.bearer(hlv1.userId(), UserRole.TRAINER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.shifts", hasSize(1)))
            .andExpect(jsonPath("$.shifts[0].id").value(hlv1Shift.intValue()));

        // 4. SUPER_ADMIN thiếu branchId -> 400; branchId không tồn tại -> 404
        var cc = sale.bearer(owner, UserRole.SUPER_ADMIN);
        for (String url : new String[]{"/api/v1/hr/shifts?from=2026-12-01&to=2026-12-07", "/api/v1/hr/staff", "/api/v1/hr/payrolls?month=2026-11"}) {
            mvc.perform(get(url).with(cc)).andExpect(status().isBadRequest());
            mvc.perform(get(url).param("branchId", "999999").with(cc)).andExpect(status().isNotFound());
        }
    }

    @Test
    @DisplayName("S3-55 / F14 & F15: quản lý CN02 bị 404 khi gỡ khuyến mãi hóa đơn CN01, từ chối/hủy bảo lưu CN01 (gồm gói toàn chuỗi), và giả mạo branchId bị bỏ qua")
    void promotionRemoveAndMembershipChangeCrossBranchIsolated() throws Exception {
        Long invCn01 = jdbc.queryForObject("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status)
            VALUES ('HD35501', ?, ?, ?, 'COUNTER', 500000, 500000, 'PENDING') RETURNING id""",
            Long.class, sale.cn01, memberCn01, receptionistCn01);

        // Gói toàn chuỗi (branch_id IS NULL) của hội viên home_branch = CN01 -> chỉ CN01 được quản lý bảo lưu
        Long chainPkg = sale.pkg("S355_CHAIN", "TIME", null, 1_000_000, null, "ACTIVE");
        Long chainMs = sale.membership(memberCn01, chainPkg, "TIME", null, "ACTIVE",
            LocalDate.of(2026, 11, 1), LocalDate.of(2027, 2, 1), null);
        Long freezeId = jdbc.queryForObject("""
            INSERT INTO membership_freezes (membership_id, requested_by, approved_by, from_date, to_date, status, decided_at)
            VALUES (?, ?, NULL, '2026-12-10', '2026-12-20', 'PENDING', NULL) RETURNING id""",
            Long.class, chainMs, receptionistCn01);

        var ql2 = sale.bearer(managerCn02, UserRole.BRANCH_MANAGER);

        // F14: gỡ mã giảm giá trên hóa đơn chi nhánh khác -> 404
        mvc.perform(delete("/api/v1/invoices/{invoiceId}/promotion", invCn01).with(ql2))
            .andExpect(status().isNotFound());

        // F15: danh sách bảo lưu/chuyển nhượng bỏ qua branchId giả mạo và ẩn gói toàn chuỗi của hội viên CN01
        mvc.perform(get("/api/v1/membership-freezes").param("branchId", String.valueOf(sale.cn01)).with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", empty()));

        mvc.perform(get("/api/v1/membership-transfers").param("branchId", String.valueOf(sale.cn01)).with(ql2))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", empty()));

        // F15: reject / cancel bảo lưu thuộc hội viên CN01 -> 404
        mvc.perform(post("/api/v1/membership-freezes/{id}/reject", freezeId).with(ql2))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/membership-freezes/{id}/cancel", freezeId).with(ql2))
            .andExpect(status().isNotFound());
    }
}
