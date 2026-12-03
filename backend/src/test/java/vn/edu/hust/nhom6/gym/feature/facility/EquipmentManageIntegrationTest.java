package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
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
 * Kiểm thử tích hợp thêm, sửa, thanh lý thiết bị (F11 T020, UC-F11.2, US-F11.2.1, AC-F11.2.1-01 đến -11).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class EquipmentManageIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long managerCn01;
    Long owner;
    Long gymCn01;
    Long gymCn02;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE audit_logs, maintenance_logs, equipment, rooms RESTART IDENTITY CASCADE");
        jdbc.update("DELETE FROM branches WHERE code NOT IN ('CN01', 'CN02')");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
        managerCn01 = sale.staff("ql.em@example.com", UserRole.BRANCH_MANAGER, cn01);
        owner = sale.staff("sa.em@example.com", UserRole.SUPER_ADMIN, null);
        gymCn01 = insertRoom(cn01, "Khu Gym", "ACTIVE");
        gymCn02 = insertRoom(cn02, "Khu Gym CN02", "ACTIVE");
    }

    @AfterEach
    void tearDown() {
        jdbc.execute("TRUNCATE TABLE audit_logs, maintenance_logs, equipment, rooms RESTART IDENTITY CASCADE");
        jdbc.update("DELETE FROM branches WHERE code NOT IN ('CN01', 'CN02')");
    }

    private Long insertRoom(Long branchId, String name, String status) {
        return jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, type, capacity, status) VALUES (?, ?, 'GYM_FLOOR', 50, ?) RETURNING id",
            Long.class, branchId, name, status);
    }

    private Long insertEquipment(Long branchId, Long roomId, String code, String name, String status) {
        return jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, room_id, code, name, type, status)
            VALUES (?, ?, ?, ?, 'Cardio', ?) RETURNING id""",
            Long.class, branchId, roomId, code, name, status);
    }

    @Test
    @DisplayName("TC-F11.2.1-01a: quản lý thêm thiết bị hợp lệ → 201 GOOD, branchId tự gắn chi nhánh quản lý (bỏ qua branchId gửi lên)")
    void managerCreatesEquipmentSuccessfully() throws Exception {
        String body = """
            {
              "name": "Máy chạy bộ T1",
              "code": "  TB-001  ",
              "type": "Cardio",
              "roomId": %d,
              "purchasedAt": "2026-12-04",
              "branchId": %d
            }
            """.formatted(gymCn01, cn02);

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.branchId").value(cn01))
            .andExpect(jsonPath("$.code").value("TB-001"))
            .andExpect(jsonPath("$.name").value("Máy chạy bộ T1"))
            .andExpect(jsonPath("$.roomId").value(gymCn01))
            .andExpect(jsonPath("$.roomName").value("Khu Gym"))
            .andExpect(jsonPath("$.status").value("GOOD"))
            .andExpect(jsonPath("$.purchasedAt").value("2026-12-04"))
            .andExpect(jsonPath("$.openLog").doesNotExist());
    }

    @Test
    @DisplayName("TC-F11.2.1-02a: mã tài sản trùng (kể cả thiết bị RETIRED hoặc chi nhánh khác) → 409; nhiều thiết bị không mã vẫn được")
    void duplicateCodeRejectedAcrossBranchesAndRetiredWhileBlankCodesAllowed() throws Exception {
        insertEquipment(cn02, gymCn02, "TB-001", "Máy CN2", "RETIRED");
        Long otherEq = insertEquipment(cn01, gymCn01, "TB-002", "Máy CN1", "GOOD");

        // Thêm trùng mã thiết bị RETIRED ở CN2 -> 409
        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy mới","code":"TB-001","roomId":%d}""".formatted(gymCn01)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Mã tài sản đã được dùng cho thiết bị khác."));

        // Sửa trùng mã -> 409
        mvc.perform(put("/api/v1/equipment/{id}", otherEq)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy sửa","code":"TB-001","roomId":%d}""".formatted(gymCn01)))
            .andExpect(status().isConflict());

        // Nhiều thiết bị cùng để trống mã (lưu NULL) -> 201 đều được
        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Tạ đơn 1","code":"   "}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").doesNotExist());
        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Tạ đơn 2","code":""}"""))
            .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("TC-F11.2.1-03a: gắn phòng chi nhánh khác hoặc phòng INACTIVE → 422 'Phòng không hợp lệ.'")
    void invalidOrInactiveRoomRejected() throws Exception {
        Long inactiveRoom = insertRoom(cn01, "Phòng cũ", "INACTIVE");

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy 1","roomId":%d}""".formatted(gymCn02)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Phòng không hợp lệ."));

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy 2","roomId":%d}""".formatted(inactiveRoom)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Phòng không hợp lệ."));
    }

    @Test
    @DisplayName("TC-F11.2.1-04a: ngày mua bằng hôm nay (05/12) → 201; ngày mai (06/12) → 422")
    void purchaseDateBoundary() throws Exception {
        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy hôm nay","purchasedAt":"2026-12-05"}"""))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy tương lai","purchasedAt":"2026-12-06"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Ngày mua không được sau hôm nay."));
    }

    @Test
    @DisplayName("TC-F11.2.1-05a: sửa thiết bị BROKEN gửi kèm status=GOOD thì tên đổi còn status vẫn BROKEN")
    void updateIgnoresStatus() throws Exception {
        Long eqId = insertEquipment(cn01, gymCn01, "TB-05", "Máy hỏng cũ", "BROKEN");

        mvc.perform(put("/api/v1/equipment/{id}", eqId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy hỏng mới","code":"TB-05","roomId":%d,"status":"GOOD","branchId":%d}"""
                    .formatted(gymCn01, cn02)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Máy hỏng mới"))
            .andExpect(jsonPath("$.status").value("BROKEN"))
            .andExpect(jsonPath("$.branchId").value(cn01));
    }

    @Test
    @DisplayName("TC-F11.2.1-06a: thanh lý thiết bị không có phiếu mở → 200 RETIRED, còn dòng CSDL, ghi audit_logs")
    void retireWritesAuditLogAndKeepsRow() throws Exception {
        Long eqId = insertEquipment(cn01, gymCn01, "TB-06", "Máy thanh lý", "GOOD");

        mvc.perform(post("/api/v1/equipment/{id}/retire", eqId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RETIRED"));

        assertThat(jdbc.queryForObject("SELECT status FROM equipment WHERE id = ?", String.class, eqId))
            .isEqualTo("RETIRED");
        Map<String, Object> audit = jdbc.queryForMap(
            "SELECT user_id, branch_id, action, entity, entity_id, old_value, new_value FROM audit_logs WHERE entity = 'equipment'");
        assertThat(((Number) audit.get("user_id")).longValue()).isEqualTo(managerCn01);
        assertThat(((Number) audit.get("branch_id")).longValue()).isEqualTo(cn01);
        assertThat(((Number) audit.get("entity_id")).longValue()).isEqualTo(eqId);
        assertThat(String.valueOf(audit.get("old_value"))).contains("GOOD");
        assertThat(String.valueOf(audit.get("new_value"))).contains("RETIRED");
    }

    @Test
    @DisplayName("TC-F11.2.1-07a: không thanh lý khi còn phiếu bảo trì mở (REPORTED/SCHEDULED/IN_PROGRESS) → 422")
    void cannotRetireWithOpenLog() throws Exception {
        for (String logStatus : new String[]{"REPORTED", "SCHEDULED", "IN_PROGRESS"}) {
            Long eqId = insertEquipment(cn01, gymCn01, "TB-07-" + logStatus, "Máy " + logStatus, "BROKEN");
            jdbc.update("""
                INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date)
                VALUES (?, ?, 'Lỗi', ?, '2026-12-07')""", eqId, managerCn01, logStatus);

            mvc.perform(post("/api/v1/equipment/{id}/retire", eqId)
                    .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Thiết bị đang có phiếu bảo trì chưa hoàn tất."));
        }
    }

    @Test
    @DisplayName("TC-F11.2.1-08a: thiết bị đã RETIRED không sửa được và không thanh lý lần nữa → 422")
    void cannotUpdateOrRetireAlreadyRetiredEquipment() throws Exception {
        Long eqId = insertEquipment(cn01, gymCn01, "TB-08", "Máy cũ", "RETIRED");

        mvc.perform(put("/api/v1/equipment/{id}", eqId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Sửa tên"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Thiết bị đã thanh lý."));

        mvc.perform(post("/api/v1/equipment/{id}/retire", eqId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Thiết bị đã thanh lý."));
    }

    @Test
    @DisplayName("TC-F11.2.1-09a: quản lý sửa thiết bị chi nhánh khác → 404; lễ tân và huấn luyện viên thêm → 403")
    void authorizationAndBranchBoundary() throws Exception {
        Long receptionist = sale.staff("lt.em9@example.com", UserRole.RECEPTIONIST, cn01);
        Long trainer = sale.staff("hlv.em9@example.com", UserRole.TRAINER, cn01);
        Long eqCn02 = insertEquipment(cn02, gymCn02, "TB-09", "Máy CN2", "GOOD");

        mvc.perform(put("/api/v1/equipment/{id}", eqCn02)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Sửa chéo"}"""))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Thiết bị không tồn tại trên hệ thống."));

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy LT"}"""))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy HLV"}"""))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F11.2.1-10a: chủ chuỗi thêm thiết bị với branchId ACTIVE → 201, thiếu branchId → 400, chi nhánh INACTIVE → 422")
    void superAdminMustChooseActiveBranchOnCreate() throws Exception {
        Long inactiveBranch = jdbc.queryForObject("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('CN03', 'Chi nhánh ngừng', '06:00', '22:00', 'INACTIVE') RETURNING id""", Long.class);

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy CN2","branchId":%d,"roomId":%d}""".formatted(cn02, gymCn02)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.branchId").value(cn02));

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy thiếu CN"}"""))
            .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/equipment")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy CN ngừng","branchId":%d}""".formatted(inactiveBranch)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chi nhánh không hợp lệ."));
    }

    @Test
    @DisplayName("TC-F11.2.1-11a: sửa tên giữ nguyên phòng đã INACTIVE → 200; đổi sang phòng INACTIVE khác → 422")
    void updateKeepsExistingInactiveRoomButRejectsSwitchingToInactiveRoom() throws Exception {
        Long oldInactive = insertRoom(cn01, "Phòng cũ 1", "INACTIVE");
        Long otherInactive = insertRoom(cn01, "Phòng cũ 2", "INACTIVE");
        Long eqId = insertEquipment(cn01, oldInactive, "TB-11", "Máy ở phòng cũ", "GOOD");

        mvc.perform(put("/api/v1/equipment/{id}", eqId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy đổi tên giữ phòng","code":"TB-11","roomId":%d}""".formatted(oldInactive)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Máy đổi tên giữ phòng"))
            .andExpect(jsonPath("$.roomId").value(oldInactive));

        mvc.perform(put("/api/v1/equipment/{id}", eqId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Máy đổi phòng ngừng","code":"TB-11","roomId":%d}""".formatted(otherInactive)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Phòng không hợp lệ."));
    }
}
