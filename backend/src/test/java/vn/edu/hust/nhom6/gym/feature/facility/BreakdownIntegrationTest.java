package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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
 * Kiểm thử tích hợp báo hỏng thiết bị {@code POST /api/v1/equipment/{id}/breakdowns}
 * (F11 T025, UC-F11.3, US-F11.3.1, AC-F11.3.1-01 đến -09).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BreakdownIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long receptionist;
    Long trainer;
    Long manager;
    Long gymCn01;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 10, 9, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE audit_logs, maintenance_logs, equipment, rooms RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
        receptionist = sale.staff("lt.bd@example.com", UserRole.RECEPTIONIST, cn01);
        jdbc.update("UPDATE staff SET full_name = 'Lễ tân An' WHERE user_id = ?", receptionist);
        trainer = sale.staff("hlv.bd@example.com", UserRole.TRAINER, cn01);
        jdbc.update("UPDATE staff SET full_name = 'HLV Bình' WHERE user_id = ?", trainer);
        manager = sale.staff("ql.bd@example.com", UserRole.BRANCH_MANAGER, cn01);
        gymCn01 = jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, type, capacity, status) VALUES (?, 'Khu Gym', 'GYM_FLOOR', 50, 'ACTIVE') RETURNING id",
            Long.class, cn01);
    }

    private Long insertEquipment(Long branchId, String code, String status) {
        return jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, room_id, code, name, type, status)
            VALUES (?, ?, ?, 'Máy chạy bộ T1', 'Cardio', ?) RETURNING id""",
            Long.class, branchId, branchId.equals(cn01) ? gymCn01 : null, code, status);
    }

    @Test
    @DisplayName("TC-F11.3.1-01a: lễ tân báo hỏng thiết bị GOOD → 201 REPORTED, reportedBy = lễ tân, máy chuyển BROKEN")
    void receptionistReportsBreakdown() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-01", "GOOD");

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Băng chạy bị trượt"}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("REPORTED"))
            .andExpect(jsonPath("$.equipmentStatus").value("BROKEN"))
            .andExpect(jsonPath("$.reportedBy").value(receptionist))
            .andExpect(jsonPath("$.reportedByName").value("Lễ tân An"))
            .andExpect(jsonPath("$.cost").doesNotExist());

        assertThat(jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eqId))
            .isEqualTo("BROKEN");
    }

    @Test
    @DisplayName("TC-F11.3.1-02a: báo hỏng thiết bị đã BROKEN hoặc MAINTENANCE → 409, không tạo phiếu mới")
    void duplicateBreakdownRejected() throws Exception {
        Long brokenEq = insertEquipment(cn01, "BD-02A", "BROKEN");
        jdbc.update("INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status) VALUES (?, ?, 'Hỏng 1', 'REPORTED')",
            brokenEq, receptionist);
        Long maintEq = insertEquipment(cn01, "BD-02B", "MAINTENANCE");
        jdbc.update("INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status) VALUES (?, ?, 'Đang sửa', 'IN_PROGRESS')",
            maintEq, receptionist);

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", brokenEq)
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Báo lại"}"""))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Thiết bị đã được báo hỏng và đang chờ xử lý."));

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", maintEq)
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Báo khi đang sửa"}"""))
            .andExpect(status().isConflict());

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM maintenance_logs WHERE equipment_id = ?", Long.class, brokenEq))
            .isEqualTo(1L);
    }

    @Test
    @DisplayName("TC-F11.3.1-03a: hai nhân viên báo hỏng cùng lúc → một 201, một 409; chỉ có một phiếu mở (NF6)")
    void concurrentBreakdownsCreateSingleOpenLog() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-03", "GOOD");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> f1 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                        .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"issue":"Hỏng luồng 1"}"""))
                    .andReturn().getResponse().getStatus();
            });
            Future<Integer> f2 = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                        .with(sale.bearer(trainer, UserRole.TRAINER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"issue":"Hỏng luồng 2"}"""))
                    .andReturn().getResponse().getStatus();
            });
            ready.await();
            start.countDown();
            assertThat(List.of(f1.get(), f2.get())).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(jdbc.queryForObject(
            "SELECT COUNT(*) FROM maintenance_logs WHERE equipment_id = ? AND status <> 'DONE'", Long.class, eqId))
            .isEqualTo(1L);
    }

    @Test
    @DisplayName("TC-F11.3.1-04a: báo hỏng thiết bị đã RETIRED → 422")
    void breakdownOnRetiredRejected() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-04", "RETIRED");

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Lỗi"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Thiết bị đã thanh lý."));
    }

    @Test
    @DisplayName("TC-F11.3.1-05a: mô tả rỗng hoặc 1.001 ký tự → 400; đúng 1.000 ký tự → 201")
    void issueLengthBoundaries() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-05", "GOOD");

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"   "}"""))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"issue\":\"" + "a".repeat(1001) + "\"}"))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"issue\":\"" + "a".repeat(1000) + "\"}"))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F11.3.1-06a: báo hỏng thiết bị chi nhánh khác → 404; hội viên → 403; không token → 401")
    void breakdownAuthorizationAndBranchScope() throws Exception {
        Long eqCn02 = insertEquipment(cn02, "BD-06", "GOOD");
        Long member = sale.staff("hv.bd6@example.com", UserRole.MEMBER, null);

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqCn02)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Lỗi"}"""))
            .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqCn02)
                .with(sale.bearer(member, UserRole.MEMBER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Lỗi"}"""))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqCn02)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Lỗi"}"""))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-F11.3.1-07a: huấn luyện viên báo hỏng thiết bị chi nhánh mình → 201, reportedBy = HLV, máy BROKEN")
    void trainerCanReportBreakdown() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-07", "GOOD");

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Dây cáp bị tưa"}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.reportedBy").value(trainer))
            .andExpect(jsonPath("$.reportedByName").value("HLV Bình"))
            .andExpect(jsonPath("$.equipmentStatus").value("BROKEN"));
    }

    @Test
    @DisplayName("TC-F11.3.1-08a: máy GOOD đã có lịch SCHEDULED hẹn trước mà báo hỏng → 200 gộp nội dung, máy BROKEN; báo tiếp → 409")
    void breakdownMergesIntoPlannedScheduleOnGoodEquipment() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-08", "GOOD");
        Long plannedLogId = jdbc.queryForObject("""
            INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date)
            VALUES (?, ?, 'Tra dầu', 'SCHEDULED', '2026-12-15') RETURNING id""",
            Long.class, eqId, manager);

        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Băng chạy kêu to"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(plannedLogId))
            .andExpect(jsonPath("$.status").value("SCHEDULED"))
            .andExpect(jsonPath("$.scheduledDate").value("2026-12-15"))
            .andExpect(jsonPath("$.reportedBy").value(manager))
            .andExpect(jsonPath("$.equipmentStatus").value("BROKEN"))
            .andExpect(jsonPath("$.issue").value("Tra dầu\n[Báo hỏng 10/12/2026 – Lễ tân An] Băng chạy kêu to"));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM maintenance_logs WHERE equipment_id = ?", Long.class, eqId))
            .isEqualTo(1L);

        // Báo hỏng lần nữa khi máy đã BROKEN -> 409
        mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"issue":"Báo lần 2"}"""))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("TC-F11.3.1-09a: thanh lý và báo hỏng cùng lúc → chỉ một thao tác thành công, không bao giờ RETIRED mà còn phiếu mở")
    void concurrentRetireAndBreakdownNeverLeavesRetiredWithOpenLog() throws Exception {
        Long eqId = insertEquipment(cn01, "BD-09", "GOOD");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Future<Integer> retireFuture = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/equipment/{id}/retire", eqId)
                        .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
                    .andReturn().getResponse().getStatus();
            });
            Future<Integer> breakdownFuture = pool.submit(() -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/equipment/{id}/breakdowns", eqId)
                        .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"issue":"Hỏng đồng thời"}"""))
                    .andReturn().getResponse().getStatus();
            });
            ready.await();
            start.countDown();

            int retireStatus = retireFuture.get();
            int breakdownStatus = breakdownFuture.get();
            assertThat(
                (retireStatus == 200 && breakdownStatus == 422)
                    || (retireStatus == 422 && breakdownStatus == 201)
            ).isTrue();
        }

        String eqStatus = jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eqId);
        Long openLogs = jdbc.queryForObject(
            "SELECT COUNT(*) FROM maintenance_logs WHERE equipment_id = ? AND status <> 'DONE'", Long.class, eqId);
        if ("RETIRED".equals(eqStatus)) {
            assertThat(openLogs).isZero();
        } else {
            assertThat(eqStatus).isEqualTo("BROKEN");
            assertThat(openLogs).isEqualTo(1L);
        }
    }
}
