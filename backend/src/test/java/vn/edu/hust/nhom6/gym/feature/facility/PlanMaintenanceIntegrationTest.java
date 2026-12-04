package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp tạo lịch bảo trì cho máy đang tốt {@code POST /api/v1/equipment/{id}/maintenance-logs}
 * (F11 T033, UC-F11.4 A2, US-F11.4.2, AC-F11.4.2-01 đến -05).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PlanMaintenanceIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long cn01;
    Long manager;
    Long receptionist;
    Long trainer;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE maintenance_logs, equipment, rooms RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        manager = sale.staff("ql.pm@example.com", UserRole.BRANCH_MANAGER, cn01);
        receptionist = sale.staff("lt.pm@example.com", UserRole.RECEPTIONIST, cn01);
        trainer = sale.staff("hlv.pm@example.com", UserRole.TRAINER, cn01);
    }

    private Long equipment(String code, String status) {
        return jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, code, name, type, status)
            VALUES (?, ?, 'Máy chạy bộ T1', 'Cardio', ?) RETURNING id""",
            Long.class, cn01, code, status);
    }

    @Test
    @DisplayName("TC-F11.4.2-01a: quản lý tạo lịch bảo trì cho máy GOOD → 201 SCHEDULED, thiết bị giữ GOOD và hiện trong lịch bảo trì")
    void managerPlansMaintenanceOnGoodEquipment() throws Exception {
        Long eqId = equipment("PM-01", "GOOD");

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu băng chạy","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("SCHEDULED"))
            .andExpect(jsonPath("$.scheduledDate").value("2026-12-15"))
            .andExpect(jsonPath("$.reportedBy").value(manager))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));

        assertThat(jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eqId))
            .isEqualTo("GOOD");

        mvc.perform(get("/api/v1/maintenance-logs").with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].equipmentId").value(eqId))
            .andExpect(jsonPath("$.content[0].scheduledDate").value("2026-12-15"));
    }

    @Test
    @DisplayName("TC-F11.4.2-02a: thiết bị đã có phiếu mở (REPORTED hoặc SCHEDULED) → tạo lịch bảo trì trả 409")
    void planRejectedWhenOpenLogExists() throws Exception {
        Long eq1 = equipment("PM-02A", "BROKEN");
        jdbc.update("INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status) VALUES (?, ?, 'Hỏng', 'REPORTED')",
            eq1, receptionist);
        Long eq2 = equipment("PM-02B", "GOOD");
        jdbc.update("INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date) VALUES (?, ?, 'Hẹn', 'SCHEDULED', '2026-12-12')",
            eq2, manager);

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eq1)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isConflict());

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eq2)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu lần 2","scheduledDate":"2026-12-16"}"""))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F11.4.2-03a: ngày hẹn quá khứ → 422; thiết bị RETIRED → 422; thiếu nội dung → 400")
    void planValidationAndRetiredGuards() throws Exception {
        Long goodEq = equipment("PM-03A", "GOOD");
        Long retiredEq = equipment("PM-03B", "RETIRED");

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", goodEq)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu","scheduledDate":"2026-12-04"}"""))
            .andExpect(status().isUnprocessableContent());

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", retiredEq)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Thiết bị đã thanh lý."));

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", goodEq)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"   ","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F11.4.2-04a: bắt đầu và hoàn tất phiếu bảo trì đã hẹn → thiết bị chuyển MAINTENANCE rồi GOOD, phiếu DONE")
    void startAndCompletePlannedMaintenance() throws Exception {
        Long eqId = equipment("PM-04", "GOOD");
        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu định kỳ","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isCreated());
        Long logId = jdbc.queryForObject("SELECT id FROM maintenance_logs WHERE equipment_id = ?", Long.class, eqId);

        clock.setVn(LocalDateTime.of(2026, 12, 15, 9, 0));
        mvc.perform(post("/api/v1/maintenance-logs/{id}/start", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
            .andExpect(jsonPath("$.equipmentStatus").value("MAINTENANCE"));

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-15","cost":150000}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));
    }

    @Test
    @DisplayName("TC-F11.4.2-05a: lễ tân và huấn luyện viên không được tạo lịch bảo trì → 403")
    void receptionistAndTrainerCannotPlanMaintenance() throws Exception {
        Long eqId = equipment("PM-05", "GOOD");

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/equipment/{id}/maintenance-logs", eqId)
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Tra dầu","scheduledDate":"2026-12-15"}"""))
            .andExpect(status().isForbidden());
    }
}
