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
 * Kiểm thử tích hợp {@code GET /api/v1/rooms} (F11, UC-F11.6, US-F11.6.1, AC-F11.6.1-01 đến -03; S3-32a #348).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RoomListIntegrationTest {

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
        jdbc.execute("TRUNCATE TABLE rooms RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
    }

    private Long insertRoom(Long branchId, String name, String type, int capacity, String status) {
        return jdbc.queryForObject("""
            INSERT INTO rooms (branch_id, name, type, capacity, status)
            VALUES (?, ?, ?, ?, ?) RETURNING id""",
            Long.class, branchId, name, type, capacity, status);
    }

    @Test
    @DisplayName("TC-F11.6.1-01a: quản lý chi nhánh xem danh sách phòng mặc định chỉ gồm phòng ACTIVE, xếp theo tên, đủ trường theo contract")
    void managerSeesOnlyActiveRoomsOrderedByName() throws Exception {
        Long manager = sale.staff("ql.room1@example.com", UserRole.BRANCH_MANAGER, cn01);
        Long studio = insertRoom(cn01, "Studio Yoga", "STUDIO", 30, "ACTIVE");
        Long gym = insertRoom(cn01, "Khu Gym", "GYM_FLOOR", 100, "ACTIVE");
        insertRoom(cn01, "Phòng cũ", "PT_ROOM", 10, "INACTIVE");

        mvc.perform(get("/api/v1/rooms").with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].id").value(gym))
            .andExpect(jsonPath("$[0].branchId").value(cn01))
            .andExpect(jsonPath("$[0].name").value("Khu Gym"))
            .andExpect(jsonPath("$[0].type").value("GYM_FLOOR"))
            .andExpect(jsonPath("$[0].capacity").value(100))
            .andExpect(jsonPath("$[0].status").value("ACTIVE"))
            .andExpect(jsonPath("$[1].id").value(studio))
            .andExpect(jsonPath("$[1].name").value("Studio Yoga"))
            .andExpect(jsonPath("$[1].capacity").value(30));
    }

    @Test
    @DisplayName("TC-F11.6.1-01b: truyền includeInactive=true trả cả phòng INACTIVE của chi nhánh, xếp theo tên")
    void includeInactiveReturnsInactiveRoomsToo() throws Exception {
        Long manager = sale.staff("ql.room2@example.com", UserRole.BRANCH_MANAGER, cn01);
        insertRoom(cn01, "Studio Yoga", "STUDIO", 30, "ACTIVE");
        insertRoom(cn01, "Khu Gym", "GYM_FLOOR", 100, "ACTIVE");
        insertRoom(cn01, "Phòng cũ", "PT_ROOM", 10, "INACTIVE");

        mvc.perform(get("/api/v1/rooms")
                .param("includeInactive", "true")
                .with(sale.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[*].name", contains("Khu Gym", "Phòng cũ", "Studio Yoga")));
    }

    @Test
    @DisplayName("TC-F11.6.1-02a: lễ tân và huấn luyện viên truyền branchId chi nhánh khác bị bỏ qua, luôn nhận phòng chi nhánh mình")
    void branchStaffIgnoresOtherBranchIdParam() throws Exception {
        Long receptionist = sale.staff("lt.room@example.com", UserRole.RECEPTIONIST, cn01);
        Long trainer = sale.staff("hlv.room@example.com", UserRole.TRAINER, cn01);
        insertRoom(cn01, "Khu Gym", "GYM_FLOOR", 100, "ACTIVE");
        insertRoom(cn01, "Studio Yoga", "STUDIO", 30, "ACTIVE");
        insertRoom(cn02, "Khu Gym CN02", "GYM_FLOOR", 80, "ACTIVE");

        mvc.perform(get("/api/v1/rooms")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].name", contains("Khu Gym", "Studio Yoga")));

        mvc.perform(get("/api/v1/rooms")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(trainer, UserRole.TRAINER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[*].name", contains("Khu Gym", "Studio Yoga")));
    }

    @Test
    @DisplayName("TC-F11.6.1-02b: chủ chuỗi lọc được theo branchId, bỏ trống trả phòng mọi chi nhánh xếp theo branchId rồi name")
    void superAdminFiltersByBranchIdOrListsAll() throws Exception {
        Long owner = sale.staff("sa.room@example.com", UserRole.SUPER_ADMIN, null);
        insertRoom(cn01, "Studio Yoga", "STUDIO", 30, "ACTIVE");
        insertRoom(cn01, "Khu Gym", "GYM_FLOOR", 100, "ACTIVE");
        Long cn02Room = insertRoom(cn02, "Khu Gym CN02", "GYM_FLOOR", 80, "ACTIVE");

        mvc.perform(get("/api/v1/rooms")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].id").value(cn02Room))
            .andExpect(jsonPath("$[0].name").value("Khu Gym CN02"));

        mvc.perform(get("/api/v1/rooms").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[*].name", contains("Khu Gym", "Studio Yoga", "Khu Gym CN02")));
    }

    @Test
    @DisplayName("TC-F11.6.1-03a: hội viên gọi GET /api/v1/rooms → 403; không gửi token → 401; nhân viên INACTIVE → 403")
    void rejectsMemberUnauthenticatedAndInactiveStaff() throws Exception {
        Long memberUser = sale.staff("hv.room@example.com", UserRole.MEMBER, null);
        Long inactiveStaff = sale.staff("lt.off@example.com", UserRole.RECEPTIONIST, cn01);
        jdbc.update("UPDATE staff SET status = 'INACTIVE' WHERE user_id = ?", inactiveStaff);

        mvc.perform(get("/api/v1/rooms")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/rooms").with(sale.bearer(memberUser, UserRole.MEMBER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/rooms").with(sale.bearer(inactiveStaff, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
    }
}
