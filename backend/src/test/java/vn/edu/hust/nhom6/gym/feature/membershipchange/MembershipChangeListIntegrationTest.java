package vn.edu.hust.nhom6.gym.feature.membershipchange;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp US-F15.6.1 — Xem danh sách yêu cầu bảo lưu và chuyển nhượng (T036: TC-F15.6.1-01a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipChangeListIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
    private static final LocalDateTime NOW_VN = TODAY.atTime(9, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long cn01;
    private Long cn02;
    private Long ownerId;
    private Long managerCn1Id;
    private Long receptionistCn1Id;
    private Long receptionistCn2Id;
    private Long memberUserId;
    private Long m1Cn1;
    private Long m2Cn1;
    private Long m3Cn2;
    private Long pkgCn1;
    private Long pkgCn2;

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

        ownerId = createUser("owner.f15l@gym.vn", UserRole.SUPER_ADMIN);
        managerCn1Id = createUser("ql1.f15l@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistCn1Id = createUser("lt1.f15l@gym.vn", UserRole.RECEPTIONIST);
        receptionistCn2Id = createUser("lt2.f15l@gym.vn", UserRole.RECEPTIONIST);
        memberUserId = createUser("hv1.f15l@gym.vn", UserRole.MEMBER);

        createStaff(managerCn1Id, cn01, "Quản lý 1");
        createStaff(receptionistCn1Id, cn01, "Lễ tân 1");
        createStaff(receptionistCn2Id, cn02, "Lễ tân 2");

        m1Cn1 = createMember("HV015060", "0915000060", cn01, "Hội viên CN1 A");
        m2Cn1 = createMember("HV015061", "0915000061", cn01, "Hội viên CN1 B");
        m3Cn2 = createMember("HV015062", "0915000062", cn02, "Hội viên CN2 C");

        pkgCn1 = createPackage("F15L_CN1", "TIME", cn01);
        pkgCn2 = createPackage("F15L_CN2", "TIME", cn02);
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.6.1-01a: Lọc danh sách bảo lưu và chuyển nhượng theo trạng thái, chi nhánh, hội viên; chủ chuỗi thấy mọi chi nhánh")
    void listFreezesAndTransfersFilteredByScopeAndStatus() throws Exception {
        Long ms1Cn1 = createMembership(m1Cn1, pkgCn1, cn01);
        Long ms2Cn1 = createMembership(m2Cn1, pkgCn1, cn01);
        Long ms3Cn2 = createMembership(m3Cn2, pkgCn2, cn02);

        // CN01: 2 PENDING, 1 APPROVED; CN02: 1 PENDING
        createFreeze(ms1Cn1, receptionistCn1Id, "PENDING");
        createFreeze(ms2Cn1, receptionistCn1Id, "PENDING");
        createFreeze(ms2Cn1, receptionistCn1Id, "APPROVED");
        createFreeze(ms3Cn2, receptionistCn2Id, "PENDING");

        String ql1Auth = JwtTestSupport.bearerToken(managerCn1Id, "ql1.f15l@gym.vn", UserRole.BRANCH_MANAGER);
        String ownerAuth = JwtTestSupport.bearerToken(ownerId, "owner.f15l@gym.vn", UserRole.SUPER_ADMIN);

        // Quản lý CN01 xem PENDING -> đúng 2 yêu cầu CN01
        mvc.perform(get("/api/v1/membership-freezes")
                .param("status", "PENDING")
                .header(HttpHeaders.AUTHORIZATION, ql1Auth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content.length()").value(2));

        // Chủ chuỗi xem PENDING -> thấy cả 3
        mvc.perform(get("/api/v1/membership-freezes")
                .param("status", "PENDING")
                .header(HttpHeaders.AUTHORIZATION, ownerAuth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3));

        // Chủ chuỗi lọc theo branchId=cn02 & memberId=m3Cn2 -> đúng 1
        mvc.perform(get("/api/v1/membership-freezes")
                .param("status", "PENDING")
                .param("branchId", String.valueOf(cn02))
                .param("memberId", String.valueOf(m3Cn2))
                .header(HttpHeaders.AUTHORIZATION, ownerAuth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].memberId").value(m3Cn2))
            .andExpect(jsonPath("$.content[0].branchId").value(cn02));

        // Chuyển nhượng: CN01 1 PENDING, CN02 1 PENDING
        Long inv1 = createInvoice(cn01, m2Cn1, "HD015001");
        Long inv2 = createInvoice(cn02, m1Cn1, "HD015002");
        jdbc.update("""
            INSERT INTO membership_transfers (from_membership_id, from_member_id, to_member_id, invoice_id, fee, status, approved_by)
            VALUES (?, ?, ?, ?, 200000, 'PENDING', ?),
                   (?, ?, ?, ?, 200000, 'PENDING', ?)
            """, ms1Cn1, m1Cn1, m2Cn1, inv1, receptionistCn1Id,
            ms3Cn2, m3Cn2, m1Cn1, inv2, receptionistCn2Id);

        mvc.perform(get("/api/v1/membership-transfers")
                .param("status", "PENDING")
                .header(HttpHeaders.AUTHORIZATION, ql1Auth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].fromMemberId").value(m1Cn1))
            .andExpect(jsonPath("$.content[0].invoiceCode").value("HD015001"));

        mvc.perform(get("/api/v1/membership-transfers")
                .param("status", "PENDING")
                .header(HttpHeaders.AUTHORIZATION, ownerAuth))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2));

        // Hội viên bị 403
        String memberAuth = JwtTestSupport.bearerToken(memberUserId, "hv1.f15l@gym.vn", UserRole.MEMBER);
        mvc.perform(get("/api/v1/membership-freezes").header(HttpHeaders.AUTHORIZATION, memberAuth))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/membership-transfers").header(HttpHeaders.AUTHORIZATION, memberAuth))
            .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------------

    private void truncateAll() {
        DatabaseCleaner.truncate(jdbc,
            "membership_transfers",
            "membership_freezes",
            "invoice_items",
            "invoices",
            "memberships",
            "packages",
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

    private Long createMember(String code, String phone, Long branchId, String fullName) {
        return jdbc.queryForObject("""
            INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
            VALUES (?, ?, ?, ?, 'ACTIVE') RETURNING id
            """, Long.class, branchId, code, fullName, phone);
    }

    private Long createPackage(String code, String type, Long branchId) {
        return jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, price, status)
            VALUES (?, ?, ?, ?, 90, 500000, 'ACTIVE') RETURNING id
            """, Long.class, branchId, code, "Gói " + code, type);
    }

    private Long createMembership(Long memberId, Long packageId, Long branchId) {
        return jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date, end_date, freeze_count, status)
            VALUES (?, ?, 'TIME', ?, ?, ?, ?, 0, 'ACTIVE') RETURNING id
            """, Long.class, memberId, packageId, branchId, branchId, TODAY.minusDays(5), TODAY.plusDays(60));
    }

    private void createFreeze(Long membershipId, Long requestedBy, String status) {
        jdbc.update("""
            INSERT INTO membership_freezes (membership_id, requested_by, from_date, to_date, status)
            VALUES (?, ?, ?, ?, ?)
            """, membershipId, requestedBy, TODAY.plusDays(1), TODAY.plusDays(10), status);
    }

    private Long createInvoice(Long branchId, Long memberId, String code) {
        return jdbc.queryForObject("""
            INSERT INTO invoices (branch_id, member_id, code, source, subtotal, discount, total, status, created_by)
            VALUES (?, ?, ?, 'COUNTER', 200000, 0, 200000, 'PENDING', ?) RETURNING id
            """, Long.class, branchId, memberId, code, receptionistCn1Id);
    }
}
