package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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
 * Kiểm thử tích hợp hẹn ngày, bắt đầu sửa, hoàn tất phiếu bảo trì
 * {@code POST /api/v1/maintenance-logs/{id}/schedule|start|complete}
 * (F11 T029, UC-F11.4, US-F11.4.1, AC-F11.4.1-01 đến -10).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MaintenanceUpdateIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long manager;
    Long manager2;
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
        cn02 = sale.cn02;
        manager = sale.staff("ql.mu1@example.com", UserRole.BRANCH_MANAGER, cn01);
        manager2 = sale.staff("ql.mu2@example.com", UserRole.BRANCH_MANAGER, cn01);
        receptionist = sale.staff("lt.mu@example.com", UserRole.RECEPTIONIST, cn01);
        trainer = sale.staff("hlv.mu@example.com", UserRole.TRAINER, cn01);
    }

    private Long equipment(Long branchId, String code, String status) {
        return jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, code, name, type, status)
            VALUES (?, ?, 'Máy chạy bộ', 'Cardio', ?) RETURNING id""",
            Long.class, branchId, code, status);
    }

    private Long log(Long eqId, Long reporter, String status, String scheduledDate, String createdAtUtc) {
        return log(eqId, reporter, "Băng chạy trượt", status, scheduledDate, createdAtUtc);
    }

    private Long log(Long eqId, Long reporter, String issue, String status, String scheduledDate, String createdAtUtc) {
        return jdbc.queryForObject("""
            INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date, created_at)
            VALUES (?, ?, ?, ?, ?::date, ?::timestamptz) RETURNING id""",
            Long.class, eqId, reporter, issue, status, scheduledDate, createdAtUtc);
    }

    @Test
    @DisplayName("TC-F11.4.1-01a: hẹn ngày sửa cho phiếu REPORTED → 200 SCHEDULED, thiết bị vẫn BROKEN")
    void scheduleReportedLogKeepsEquipmentBroken() throws Exception {
        Long eqId = equipment(cn01, "MU-01", "BROKEN");
        Long logId = log(eqId, receptionist, "REPORTED", null, "2026-12-05T02:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/schedule", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"scheduledDate":"2026-12-07"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SCHEDULED"))
            .andExpect(jsonPath("$.scheduledDate").value("2026-12-07"))
            .andExpect(jsonPath("$.equipmentStatus").value("BROKEN"));
    }

    @Test
    @DisplayName("TC-F11.4.1-02a: ngày hẹn bằng hôm nay (05/12) → 200; hôm qua (04/12) → 422")
    void scheduleDateBoundary() throws Exception {
        Long eqId = equipment(cn01, "MU-02", "BROKEN");
        Long logId = log(eqId, receptionist, "REPORTED", null, "2026-12-05T02:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/schedule", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"scheduledDate":"2026-12-05"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scheduledDate").value("2026-12-05"));

        mvc.perform(post("/api/v1/maintenance-logs/{id}/schedule", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"scheduledDate":"2026-12-04"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Ngày hẹn bảo trì phải từ hôm nay trở đi."));
    }

    @Test
    @DisplayName("TC-F11.4.1-03a: dời ngày hẹn cho phiếu SCHEDULED → 200 cập nhật scheduledDate mới")
    void rescheduleScheduledLog() throws Exception {
        Long eqId = equipment(cn01, "MU-03", "BROKEN");
        Long logId = log(eqId, receptionist, "SCHEDULED", "2026-12-07", "2026-12-05T02:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/schedule", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"scheduledDate":"2026-12-10"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SCHEDULED"))
            .andExpect(jsonPath("$.scheduledDate").value("2026-12-10"));
    }

    @Test
    @DisplayName("TC-F11.4.1-04a: bắt đầu sửa từ REPORTED hoặc SCHEDULED → 200 IN_PROGRESS, thiết bị MAINTENANCE")
    void startTransitionsLogAndEquipment() throws Exception {
        Long eq1 = equipment(cn01, "MU-04A", "BROKEN");
        Long log1 = log(eq1, receptionist, "REPORTED", null, "2026-12-05T02:00:00Z");
        Long eq2 = equipment(cn01, "MU-04B", "BROKEN");
        Long log2 = log(eq2, receptionist, "SCHEDULED", "2026-12-06", "2026-12-05T02:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/start", log1)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
            .andExpect(jsonPath("$.equipmentStatus").value("MAINTENANCE"));

        mvc.perform(post("/api/v1/maintenance-logs/{id}/start", log2)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
            .andExpect(jsonPath("$.equipmentStatus").value("MAINTENANCE"));
    }

    @Test
    @DisplayName("TC-F11.4.1-05a: hoàn tất phiếu IN_PROGRESS → 200 DONE, completedDate, cost=350000, thiết bị GOOD")
    void completeTransitionsToDoneAndGood() throws Exception {
        Long eqId = equipment(cn01, "MU-05", "MAINTENANCE");
        Long logId = log(eqId, receptionist, "IN_PROGRESS", "2026-12-04", "2026-12-03T02:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":350000}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.completedDate").value("2026-12-05"))
            .andExpect(jsonPath("$.cost").value(350000))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));

        assertThat(jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eqId))
            .isEqualTo("GOOD");
    }

    @Test
    @DisplayName("TC-F11.4.1-06a: biên ngày hoàn tất theo ngày Việt Nam của created_at (23:30 UTC ngày 02/12 = 06:30 VN ngày 03/12)")
    void completedDateBoundaryUsesVietnamTimezone() throws Exception {
        // 2026-12-02T23:30:00Z == 2026-12-03 06:30+07 (ngày báo hỏng VN là 03/12, không phải 02/12)
        Long eq1 = equipment(cn01, "MU-06A", "MAINTENANCE");
        Long logEarlyVn = log(eq1, receptionist, "IN_PROGRESS", null, "2026-12-02T23:30:00Z");

        // 02/12 (trước ngày báo hỏng VN 03/12) -> 422
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logEarlyVn)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-02","cost":0}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Ngày hoàn tất phải từ ngày báo hỏng đến hôm nay."));

        // 06/12 (sau hôm nay 05/12) -> 422
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logEarlyVn)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-06","cost":0}"""))
            .andExpect(status().isUnprocessableContent());

        // Đúng biên dưới 03/12 -> 200
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logEarlyVn)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-03","cost":0}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reportedDate").value("2026-12-03"))
            .andExpect(jsonPath("$.completedDate").value("2026-12-03"));

        // Đúng biên trên 05/12 -> 200
        Long eq2 = equipment(cn01, "MU-06B", "MAINTENANCE");
        Long logUpper = log(eq2, receptionist, "IN_PROGRESS", null, OffsetDateTime.parse("2026-12-03T05:00:00Z").toString());
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logUpper)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05"}"""))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F11.4.1-07a: chi phí 0 và bỏ trống được; chi phí âm (-1) → 400")
    void costValidationBoundaries() throws Exception {
        Long eq1 = equipment(cn01, "MU-07A", "MAINTENANCE");
        Long log1 = log(eq1, receptionist, "IN_PROGRESS", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log1)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":-1}"""))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log1)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":0}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cost").value(0));

        Long eq2 = equipment(cn01, "MU-07B", "MAINTENANCE");
        Long log2 = log(eq2, receptionist, "IN_PROGRESS", null, "2026-12-05T01:00:00Z");
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log2)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.cost").doesNotExist());
    }

    @Test
    @DisplayName("TC-F11.4.1-08a: bước chuyển không hợp lệ (hẹn ngày khi IN_PROGRESS; cập nhật phiếu DONE) → 409")
    void invalidTransitionsReturn409() throws Exception {
        Long eqInProg = equipment(cn01, "MU-08A", "MAINTENANCE");
        Long logInProg = log(eqInProg, receptionist, "IN_PROGRESS", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/schedule", logInProg)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"scheduledDate":"2026-12-08"}"""))
            .andExpect(status().isConflict());

        Long eqDone = equipment(cn01, "MU-08B", "GOOD");
        Long logDone = log(eqDone, receptionist, "DONE", "2026-12-04", "2026-12-03T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/start", logDone)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logDone)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":1000}"""))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F11.4.1-09a: hai quản lý cùng hoàn tất một phiếu đồng thời → một 200, một 409 (NF6)")
    void concurrentCompleteYieldsOne200AndOne409() throws Exception {
        Long eqId = equipment(cn01, "MU-09", "MAINTENANCE");
        Long logId = log(eqId, receptionist, "IN_PROGRESS", null, "2026-12-05T01:00:00Z");

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> f1 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logId)
                        .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"completedDate":"2026-12-05","cost":100000}"""))
                    .andReturn().getResponse().getStatus();
            });
            Future<Integer> f2 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logId)
                        .with(sale.bearer(manager2, UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"completedDate":"2026-12-05","cost":200000}"""))
                    .andReturn().getResponse().getStatus();
            });
            ready.await();
            start.countDown();
            assertThat(List.of(f1.get(), f2.get())).containsExactlyInAnyOrder(200, 409);
        }
    }

    @Test
    @DisplayName("TC-F11.4.1-10a: lễ tân/HLV gọi hẹn ngày, bắt đầu, hoàn tất → 403; quản lý chi nhánh khác → 404")
    void authorizationAndBranchBoundary() throws Exception {
        Long eqCn01 = equipment(cn01, "MU-10A", "BROKEN");
        Long logCn01 = log(eqCn01, receptionist, "REPORTED", null, "2026-12-05T01:00:00Z");
        Long eqCn02 = equipment(cn02, "MU-10B", "BROKEN");
        Long logCn02 = log(eqCn02, receptionist, "REPORTED", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/schedule", logCn01)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"scheduledDate":"2026-12-07"}"""))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/maintenance-logs/{id}/start", logCn01)
                .with(sale.bearer(trainer, UserRole.TRAINER)))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logCn01)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05"}"""))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/maintenance-logs/{id}/start", logCn02)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Phiếu bảo trì không tồn tại trên hệ thống."));
    }

    @Test
    @DisplayName("TC-F11.4.1-11a: hoàn tất phiếu báo nhầm (cost=0 hoặc bỏ trống) → 200 DONE, cost=0, thêm tiền tố Báo nhầm: (không lặp), thiết bị GOOD")
    void completeFalseAlarmPrefixesIssueAndResetsEquipmentToGood() throws Exception {
        Long eq1 = equipment(cn01, "MU-11A", "BROKEN");
        Long log1 = log(eq1, receptionist, "Băng chạy trượt", "REPORTED", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log1)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":0,"falseAlarm":true}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.completedDate").value("2026-12-05"))
            .andExpect(jsonPath("$.cost").value(0))
            .andExpect(jsonPath("$.issue").value("Báo nhầm: Băng chạy trượt"))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));

        assertThat(jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eq1))
            .isEqualTo("GOOD");
        assertThat(jdbc.queryForObject("SELECT issue FROM maintenance_logs WHERE id = ?", String.class, log1))
            .isEqualTo("Báo nhầm: Băng chạy trượt");

        // Bỏ trống cost khi falseAlarm=true cũng đặt về 0 và không lặp tiền tố nếu đã bắt đầu bằng "Báo nhầm"
        Long eq2 = equipment(cn01, "MU-11B", "BROKEN");
        Long log2 = log(eq2, receptionist, "Báo nhầm: máy vẫn chạy tốt", "REPORTED", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log2)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","falseAlarm":true}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.cost").value(0))
            .andExpect(jsonPath("$.issue").value("Báo nhầm: máy vẫn chạy tốt"))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));
    }

    @Test
    @DisplayName("TC-F11.4.1-11b: hoàn tất phiếu báo nhầm với chi phí khác 0 → 422, phiếu và thiết bị không đổi")
    void completeFalseAlarmWithNonZeroCostReturns422() throws Exception {
        Long eqId = equipment(cn01, "MU-11C", "BROKEN");
        Long logId = log(eqId, receptionist, "Băng chạy trượt", "REPORTED", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", logId)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":50000,"falseAlarm":true}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Phiếu báo nhầm phải có chi phí bằng 0."));

        assertThat(jdbc.queryForObject("SELECT status FROM maintenance_logs WHERE id = ?", String.class, logId))
            .isEqualTo("REPORTED");
        assertThat(jdbc.queryForObject("SELECT issue FROM maintenance_logs WHERE id = ?", String.class, logId))
            .isEqualTo("Băng chạy trượt");
        assertThat(jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eqId))
            .isEqualTo("BROKEN");
    }

    @Test
    @DisplayName("TC-F11.4.1-11c: hoàn tất không gửi falseAlarm hoặc falseAlarm=false giữ nguyên hành vi cũ, không đổi nội dung phiếu")
    void completeWithoutFalseAlarmKeepsIssueUnchanged() throws Exception {
        Long eq1 = equipment(cn01, "MU-11D", "MAINTENANCE");
        Long log1 = log(eq1, receptionist, "Thay dây cáp", "IN_PROGRESS", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log1)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":200000}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.cost").value(200000))
            .andExpect(jsonPath("$.issue").value("Thay dây cáp"))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));

        Long eq2 = equipment(cn01, "MU-11E", "MAINTENANCE");
        Long log2 = log(eq2, receptionist, "Vệ sinh động cơ", "IN_PROGRESS", null, "2026-12-05T01:00:00Z");

        mvc.perform(post("/api/v1/maintenance-logs/{id}/complete", log2)
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"completedDate":"2026-12-05","cost":0,"falseAlarm":false}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DONE"))
            .andExpect(jsonPath("$.cost").value(0))
            .andExpect(jsonPath("$.issue").value("Vệ sinh động cơ"))
            .andExpect(jsonPath("$.equipmentStatus").value("GOOD"));
    }
}
