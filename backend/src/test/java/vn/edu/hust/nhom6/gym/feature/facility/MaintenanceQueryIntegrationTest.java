package vn.edu.hust.nhom6.gym.feature.facility;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp lịch bảo trì và lịch sử bảo trì một thiết bị (F11 T035, UC-F11.5, US-F11.5.1, AC-F11.5.1-01 đến -04).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MaintenanceQueryIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long manager;
    Long receptionist;
    Long trainer;

    @BeforeEach
    void setUp() {
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE maintenance_logs, equipment, rooms RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
        manager = sale.staff("ql.mq@example.com", UserRole.BRANCH_MANAGER, cn01);
        receptionist = sale.staff("lt.mq@example.com", UserRole.RECEPTIONIST, cn01);
        jdbc.update("UPDATE staff SET full_name = 'Lễ tân Chi' WHERE user_id = ?", receptionist);
        trainer = sale.staff("hlv.mq@example.com", UserRole.TRAINER, cn01);
        jdbc.update("UPDATE staff SET full_name = 'HLV Dũng' WHERE user_id = ?", trainer);
    }

    private Long equipment(Long branchId, String code, String status) {
        return jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, code, name, type, status)
            VALUES (?, ?, 'Máy ' || ?, 'Cardio', ?) RETURNING id""",
            Long.class, branchId, code, code, status);
    }

    private Long log(Long eqId, Long reporter, String issue, String status, String scheduledDate,
            String completedDate, Integer cost, String createdAtUtc) {
        return jdbc.queryForObject("""
            INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date, completed_date, cost, created_at)
            VALUES (?, ?, ?, ?, ?::date, ?::date, ?, ?::timestamptz) RETURNING id""",
            Long.class, eqId, reporter, issue, status, scheduledDate, completedDate, cost, createdAtUtc);
    }

    @Test
    @DisplayName("TC-F11.5.1-01a: lịch bảo trì xếp theo scheduledDate tăng dần, phiếu chưa hẹn ở cuối, ẩn phiếu DONE; from > to trả 400")
    void scheduleOrdersByScheduledDateNullsLastAndExcludesDone() throws Exception {
        Long eqA = equipment(cn01, "MQ-A", "BROKEN");
        Long eqB = equipment(cn01, "MQ-B", "BROKEN");
        Long eqC = equipment(cn01, "MQ-C", "BROKEN");
        Long eqD = equipment(cn01, "MQ-D", "GOOD");

        Long logA = log(eqA, receptionist, "Phiếu A", "SCHEDULED", "2026-12-10", null, null, "2026-12-01T02:00:00Z");
        Long logB = log(eqB, receptionist, "Phiếu B", "SCHEDULED", "2026-12-07", null, null, "2026-12-02T02:00:00Z");
        Long logC = log(eqC, trainer, "Phiếu C", "REPORTED", null, null, null, "2026-12-03T02:00:00Z");
        log(eqD, manager, "Phiếu D xong", "DONE", "2026-12-04", "2026-12-04", 200000, "2026-12-01T01:00:00Z");

        mvc.perform(get("/api/v1/maintenance-logs").with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(3)))
            .andExpect(jsonPath("$.content[*].id", contains(logB.intValue(), logA.intValue(), logC.intValue())));

        // Lọc khoảng ngày from..to -> loại phiếu chưa hẹn (logC)
        mvc.perform(get("/api/v1/maintenance-logs")
                .param("from", "2026-12-06")
                .param("to", "2026-12-09")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].id").value(logB));

        // from > to -> 400
        mvc.perform(get("/api/v1/maintenance-logs")
                .param("from", "2026-12-10")
                .param("to", "2026-12-05")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F11.5.1-02a: lịch sử bảo trì một thiết bị trả đủ mọi phiếu mới nhất trước kèm tên người báo")
    void equipmentHistoryNewestFirstWithReporterName() throws Exception {
        Long eqId = equipment(cn01, "MQ-02", "BROKEN");
        Long oct = log(eqId, receptionist, "Sửa tháng 10", "DONE", "2026-10-10", "2026-10-11", 150000, "2026-10-09T02:00:00Z");
        Long nov = log(eqId, trainer, "Sửa tháng 11", "DONE", "2026-11-10", "2026-11-11", 250000, "2026-11-09T02:00:00Z");
        Long dec = log(eqId, trainer, "Hỏng tháng 12", "REPORTED", null, null, null, "2026-12-05T02:00:00Z");

        mvc.perform(get("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(3)))
            .andExpect(jsonPath("$.content[*].id", contains(dec.intValue(), nov.intValue(), oct.intValue())))
            .andExpect(jsonPath("$.content[0].reportedByName").value("HLV Dũng"))
            .andExpect(jsonPath("$.content[1].cost").value(250000))
            .andExpect(jsonPath("$.content[2].reportedByName").value("Lễ tân Chi"))
            .andExpect(jsonPath("$.content[2].cost").value(150000));
    }

    @Test
    @DisplayName("TC-F11.5.1-03a: nhân viên chi nhánh A xem lịch sử thiết bị chi nhánh B → 404; hội viên → 403")
    void historyBranchBoundaryAndMemberForbidden() throws Exception {
        Long eqCn02 = equipment(cn02, "MQ-03", "GOOD");
        Long member = sale.staff("hv.mq3@example.com", UserRole.MEMBER, null);

        mvc.perform(get("/api/v1/equipment/{id}/maintenance-logs", eqCn02)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/equipment/{id}/maintenance-logs", eqCn02)
                .with(sale.bearer(member, UserRole.MEMBER)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/maintenance-logs")
                .with(sale.bearer(member, UserRole.MEMBER)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F11.5.1-04a: ẩn chi phí (cost = null) với lễ tân và huấn luyện viên ở cả lịch sử và lịch bảo trì lọc DONE; quản lý thấy 350000")
    void hidesCostForReceptionistAndTrainer() throws Exception {
        Long eqId = equipment(cn01, "MQ-04", "GOOD");
        log(eqId, receptionist, "Thay dây cáp", "DONE", "2026-12-01", "2026-12-02", 350000, "2026-12-01T02:00:00Z");

        // Lịch sử thiết bị: LT, HLV -> cost null; QL -> 350000
        mvc.perform(get("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].cost").doesNotExist());

        mvc.perform(get("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(trainer, UserRole.TRAINER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].cost").doesNotExist());

        mvc.perform(get("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].cost").value(350000));

        // Lịch bảo trì lọc status=DONE: LT, HLV -> cost null; QL -> 350000
        mvc.perform(get("/api/v1/maintenance-logs")
                .param("status", "DONE")
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].cost").doesNotExist());

        mvc.perform(get("/api/v1/maintenance-logs")
                .param("status", "DONE")
                .with(sale.bearer(trainer, UserRole.TRAINER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].cost").doesNotExist());

        mvc.perform(get("/api/v1/maintenance-logs")
                .param("status", "DONE")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].cost").value(350000));
    }
}
