package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures.StaffAccount;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class StaffSalaryIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    HrFixtures fx;
    Long owner;
    StaffAccount ql1;
    StaffAccount ql1Other;
    StaffAccount lt1;
    StaffAccount hlv1;
    StaffAccount hlvCn2;

    @BeforeEach
    void setUp() {
        fx = new HrFixtures(jdbc, tokens);
        fx.reset();
        owner = fx.owner("owner@gym.vn");
        ql1 = fx.staff("ql1@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "QL01", "Quản lý A", "0901111111", 12_000_000, null, "ACTIVE");
        ql1Other = fx.staff("ql2@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "QL02", "Quản lý B", "0901111112", 12_000_000, null, "ACTIVE");
        lt1 = fx.staff("lt1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT01", "Lễ tân A", "0902222222", 6_000_000, null, "ACTIVE");
        hlv1 = fx.staff("hlv1@gym.vn", UserRole.TRAINER, fx.cn01, "HLV01", "HLV A", "0903333333", 8_000_000, new BigDecimal("0.1000"), "ACTIVE");
        hlvCn2 = fx.staff("hlv2@gym.vn", UserRole.TRAINER, fx.cn02, "HLV02", "HLV CN2", "0904444444", 8_000_000, new BigDecimal("0.1000"), "ACTIVE");
    }

    @Test
    @DisplayName("TC-F13.4.1-01a: Danh sách nhân viên sắp theo vai trò và tên, gắn đúng canEditSalary")
    void listStaffSortedWithEditFlags() throws Exception {
        mvc.perform(get("/api/v1/hr/staff")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.staff.length()").value(4))
                .andExpect(jsonPath("$.staff[0].role").value("BRANCH_MANAGER"))
                .andExpect(jsonPath("$.staff[0].canEditSalary").value(false))
                .andExpect(jsonPath("$.staff[1].role").value("BRANCH_MANAGER"))
                .andExpect(jsonPath("$.staff[1].canEditSalary").value(false))
                .andExpect(jsonPath("$.staff[2].role").value("RECEPTIONIST"))
                .andExpect(jsonPath("$.staff[2].canEditSalary").value(true))
                .andExpect(jsonPath("$.staff[3].role").value("TRAINER"))
                .andExpect(jsonPath("$.staff[3].commissionPercent").value(10))
                .andExpect(jsonPath("$.staff[3].canEditSalary").value(true));

        mvc.perform(get("/api/v1/hr/staff")
                        .param("branchId", String.valueOf(fx.cn01))
                        .with(fx.bearer(owner, UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.staff[0].canEditSalary").value(true));
    }

    @Test
    @DisplayName("TC-F13.4.1-02a: Sửa lương và hoa hồng lưu commission_rate = 0.1250 và ghi một dòng audit_logs")
    void updateSalaryAndCommissionWritesAuditLog() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/{id}/salary", hlv1.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 9000000, "commissionPercent": 12.5}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseSalary").value(9_000_000))
                .andExpect(jsonPath("$.commissionPercent").value(12.5));

        Map<String, Object> staffRow = jdbc.queryForMap(
                "SELECT base_salary, commission_rate FROM staff WHERE id = ?", hlv1.staffId());
        assertThat(((Number) staffRow.get("base_salary")).intValue()).isEqualTo(9_000_000);
        assertThat((BigDecimal) staffRow.get("commission_rate")).isEqualByComparingTo("0.1250");

        assertThat(fx.count("audit_logs")).isEqualTo(1);
        Map<String, Object> audit = jdbc.queryForMap(
                "SELECT action, entity, entity_id, old_value::text, new_value::text FROM audit_logs");
        assertThat(audit.get("action")).isEqualTo("UPDATE");
        assertThat(audit.get("entity")).isEqualTo("staff");
        assertThat(((Number) audit.get("entity_id")).longValue()).isEqualTo(hlv1.staffId());
        assertThat((String) audit.get("old_value")).contains("baseSalary", "commissionRate");
        assertThat((String) audit.get("new_value")).contains("9000000", "0.125");
    }

    @Test
    @DisplayName("TC-F13.4.1-04a: Gán tỷ lệ hoa hồng cho lễ tân trả 422 và không ghi audit_logs")
    void rejectsCommissionForNonTrainer() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/{id}/salary", lt1.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 7000000, "commissionPercent": 5}
                                """))
                .andExpect(status().isUnprocessableEntity());

        assertThat(fx.count("audit_logs")).isZero();
    }

    @Test
    @DisplayName("TC-F13.4.1-11a: Sửa lương nhân viên đã ngừng làm việc trả 422, không đổi lương và không ghi audit_logs")
    void rejectsInactiveStaff() throws Exception {
        var resigned = fx.staff("nghi@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT09", "Lễ tân nghỉ", "0905555555", 6_000_000, null, "INACTIVE");

        mvc.perform(put("/api/v1/hr/staff/{id}/salary", resigned.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 7000000, "commissionPercent": null}
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Nhân viên đã ngừng làm việc."));

        assertThat(jdbc.queryForObject("SELECT base_salary FROM staff WHERE id = ?", Integer.class, resigned.staffId()))
                .isEqualTo(6_000_000);
        assertThat(fx.count("audit_logs")).isZero();
    }

    @Test
    @DisplayName("TC-F13.4.1-05a: Quản lý sửa lương chính mình hoặc quản lý khác bị 403")
    void managerCannotEditSelfOrPeerManager() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/{id}/salary", ql1.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 15000000}
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/hr/staff/{id}/salary", ql1Other.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 15000000}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F13.4.1-06a: Chủ chuỗi sửa được lương quản lý và audit_logs ghi actor là chủ chuỗi")
    void ownerCanEditManagerSalary() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/{id}/salary", ql1.staffId())
                        .with(fx.bearer(owner, UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 14000000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseSalary").value(14_000_000));

        Long actorId = jdbc.queryForObject("SELECT user_id FROM audit_logs", Long.class);
        assertThat(actorId).isEqualTo(owner);
    }

    @Test
    @DisplayName("TC-F13.4.1-07a: Quản lý sửa lương nhân viên chi nhánh khác bị 403")
    void managerCannotEditOtherBranchStaff() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/{id}/salary", hlvCn2.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 9000000, "commissionPercent": 15}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F13.4.1-08a: Đổi tỷ lệ hoa hồng không làm thay đổi commission_amount của pt_sessions cũ")
    void updatingCommissionRateDoesNotMutatePastPtSessions() throws Exception {
        Long memberId = jdbc.queryForObject("""
                INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
                VALUES (?, 'HV000999', 'Hội viên PT', '0909999999', 'ACTIVE') RETURNING id""",
                Long.class, fx.cn01);
        Long pkgId = jdbc.queryForObject("""
                INSERT INTO packages (branch_id, code, name, type, duration_days, session_count, price, status)
                VALUES (?, 'PT10', 'Gói PT 10', 'PT', 60, 10, 5000000, 'ACTIVE') RETURNING id""",
                Long.class, fx.cn01);
        Long msId = jdbc.queryForObject("""
                INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id,
                    start_date, end_date, total_sessions, remaining_sessions, status)
                VALUES (?, ?, 'PT', ?, ?, '2026-12-01', '2027-01-30', 10, 9, 'ACTIVE') RETURNING id""",
                Long.class, memberId, pkgId, fx.cn01, fx.cn01);
        Long ptId = jdbc.queryForObject("""
                INSERT INTO pt_sessions (membership_id, member_id, trainer_id, branch_id, start_at, end_at,
                    status, commission_amount)
                VALUES (?, ?, ?, ?, ?, ?, 'DONE', 50000) RETURNING id""",
                Long.class,
                msId,
                memberId,
                hlv1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-04T02:00:00Z"),
                OffsetDateTime.parse("2026-12-04T03:00:00Z"));

        mvc.perform(put("/api/v1/hr/staff/{id}/salary", hlv1.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 8000000, "commissionPercent": 20}
                                """))
                .andExpect(status().isOk());

        Integer oldCommission = jdbc.queryForObject(
                "SELECT commission_amount FROM pt_sessions WHERE id = ?", Integer.class, ptId);
        assertThat(oldCommission).isEqualTo(50_000);
    }

    @Test
    @DisplayName("TC-F13.4.1-09a: Gửi lại đúng giá trị lương và hoa hồng cũ không ghi audit_logs")
    void noOpSalaryUpdateDoesNotWriteAuditLog() throws Exception {
        mvc.perform(put("/api/v1/hr/staff/{id}/salary", hlv1.staffId())
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 8000000, "commissionPercent": 10}
                                """))
                .andExpect(status().isOk());

        assertThat(fx.count("audit_logs")).isZero();
    }

    @Test
    @DisplayName("TC-F13.4.1-10a: Lễ tân và huấn luyện viên gọi API lương bị 403")
    void rejectsReceptionistAndTrainer() throws Exception {
        mvc.perform(get("/api/v1/hr/staff")
                        .with(fx.bearer(lt1.userId(), UserRole.RECEPTIONIST)))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/hr/staff/{id}/salary", hlv1.staffId())
                        .with(fx.bearer(hlv1.userId(), UserRole.TRAINER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"baseSalary": 9000000, "commissionPercent": 15}
                                """))
                .andExpect(status().isForbidden());
    }
}
