package vn.edu.hust.nhom6.gym.feature.facility;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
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
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp {@code GET /api/v1/equipment} (F11 T016, UC-F11.1, US-F11.1.1, AC-F11.1.1-01 đến -04).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EquipmentListIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    SaleFixtures sale;
    Long cn01;
    Long cn02;

    @BeforeEach
    void setUp() {
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE maintenance_logs, equipment, rooms RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
    }

    @Test
    @Transactional
    @DisplayName("TC-F11.1.1-04b: Phân biệt chi nhánh đã ngừng và chi nhánh không tồn tại trên ba API danh sách")
    void ownerCanReadClosedBranchButUnknownBranchReturnsNotFound() throws Exception {
        Long owner = sale.staff("owner.list@example.com", UserRole.SUPER_ADMIN, null);
        jdbc.update("UPDATE branches SET status='INACTIVE' WHERE id=?", cn02);
        for (String path : new String[]{"/api/v1/rooms", "/api/v1/equipment", "/api/v1/maintenance-logs"}) {
            mvc.perform(get(path).param("branchId", "99999").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
                .andExpect(status().isNotFound());
            mvc.perform(get(path).param("branchId", cn02.toString()).with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk());
        }
    }

    private Long room(Long branchId, String name) {
        return jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, type, capacity, status) VALUES (?, ?, 'GYM_FLOOR', 50, 'ACTIVE') RETURNING id",
            Long.class, branchId, name);
    }

    private Long equipment(Long branchId, Long roomId, String code, String name, String status) {
        return jdbc.queryForObject("""
            INSERT INTO equipment (branch_id, room_id, code, name, type, status)
            VALUES (?, ?, ?, ?, 'Cardio', ?) RETURNING id""",
            Long.class, branchId, roomId, code, name, status);
    }

    @Test
    @DisplayName("TC-F11.1.1-01a: danh sách mặc định ẩn thiết bị RETIRED và đính kèm openLog cho thiết bị BROKEN")
    void defaultListHidesRetiredAndIncludesOpenLog() throws Exception {
        Long receptionist = sale.staff("lt.el1@example.com", UserRole.RECEPTIONIST, cn01);
        Long gym = room(cn01, "Khu Gym");
        equipment(cn01, gym, "TB-01", "Xe đạp 1", "GOOD");
        equipment(cn01, gym, "TB-02", "Xe đạp 2", "GOOD");
        equipment(cn01, gym, "TB-03", "Xe đạp 3", "GOOD");
        Long brokenId = equipment(cn01, gym, "TB-04", "Máy chạy bộ 1", "BROKEN");
        equipment(cn01, gym, "TB-05", "Máy cũ thanh lý", "RETIRED");
        Long logId = jdbc.queryForObject("""
            INSERT INTO maintenance_logs (equipment_id, reported_by, issue, status, scheduled_date)
            VALUES (?, ?, 'Trượt băng chạy', 'SCHEDULED', '2026-12-07') RETURNING id""",
            Long.class, brokenId, receptionist);

        mvc.perform(get("/api/v1/equipment").with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(4))
            .andExpect(jsonPath("$.content", hasSize(4)))
            .andExpect(jsonPath("$.content[?(@.code=='TB-04')].openLog.id",
                org.hamcrest.Matchers.contains(logId.intValue())))
            .andExpect(jsonPath("$.content[?(@.code=='TB-04')].openLog.status",
                org.hamcrest.Matchers.contains("SCHEDULED")))
            .andExpect(jsonPath("$.content[?(@.code=='TB-04')].openLog.scheduledDate",
                org.hamcrest.Matchers.contains("2026-12-07")))
            .andExpect(jsonPath("$.content[?(@.code=='TB-01')].openLog",
                org.hamcrest.Matchers.contains(nullValue())));
    }

    @Test
    @DisplayName("TC-F11.1.1-02a: lọc kết hợp roomId, status và tìm kiếm từ khóa q (thoát ký tự đặc biệt)")
    void filtersByRoomStatusAndKeyword() throws Exception {
        Long manager = sale.staff("ql.el2@example.com", UserRole.BRANCH_MANAGER, cn01);
        Long gym = room(cn01, "Khu Gym");
        Long yoga = room(cn01, "Studio Yoga");
        equipment(cn01, gym, "TB-11", "Máy chạy bộ T1", "GOOD");
        equipment(cn01, gym, "TB-12", "Máy chạy bộ T2", "BROKEN");
        equipment(cn01, yoga, "TB-13", "Bóng tập Yoga", "GOOD");

        mvc.perform(get("/api/v1/equipment")
                .param("roomId", String.valueOf(gym))
                .param("status", "BROKEN")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("TB-12"));

        mvc.perform(get("/api/v1/equipment")
                .param("q", "chạy")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(2)))
            .andExpect(jsonPath("$.content[*].code", containsInAnyOrder("TB-11", "TB-12")));

        mvc.perform(get("/api/v1/equipment")
                .param("q", "%")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    @DisplayName("TC-F11.1.1-03a: lọc status=RETIRED trả đúng thiết bị đã thanh lý")
    void filterRetiredReturnsRetiredEquipment() throws Exception {
        Long trainer = sale.staff("hlv.el3@example.com", UserRole.TRAINER, cn01);
        Long gym = room(cn01, "Khu Gym");
        equipment(cn01, gym, "TB-21", "Máy đang tốt", "GOOD");
        equipment(cn01, gym, "TB-22", "Máy đã thanh lý", "RETIRED");

        mvc.perform(get("/api/v1/equipment")
                .param("status", "RETIRED")
                .with(sale.bearer(trainer, UserRole.TRAINER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("TB-22"))
            .andExpect(jsonPath("$.content[0].status").value("RETIRED"));
    }

    @Test
    @DisplayName("TC-F11.1.1-04a: phân phạm vi chi nhánh (QL thấy CN mình, CC thấy tất cả/lọc branchId), HV 403, không token 401")
    void branchScopeAndAuthorization() throws Exception {
        Long managerCn01 = sale.staff("ql.el4@example.com", UserRole.BRANCH_MANAGER, cn01);
        Long owner = sale.staff("sa.el4@example.com", UserRole.SUPER_ADMIN, null);
        Long member = sale.staff("hv.el4@example.com", UserRole.MEMBER, null);
        Long gym1 = room(cn01, "Khu Gym");
        Long gym2 = room(cn02, "Khu Gym CN02");
        equipment(cn01, gym1, "TB-31", "Máy CN1 A", "GOOD");
        equipment(cn01, gym1, "TB-32", "Máy CN1 B", "GOOD");
        equipment(cn02, gym2, "TB-33", "Máy CN2 A", "GOOD");

        mvc.perform(get("/api/v1/equipment")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2));

        mvc.perform(get("/api/v1/equipment").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3));

        mvc.perform(get("/api/v1/equipment")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].code").value("TB-33"));

        mvc.perform(get("/api/v1/equipment").with(sale.bearer(member, UserRole.MEMBER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/equipment")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/equipment").param("status", "INVALID").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isBadRequest());
    }
}
