package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp API đặt mức cảnh báo tồn kho F12 (T023: TC-F12.3.2-01a đến 04a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MinQuantityIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 12, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branch1Id;
    private Long branch2Id;
    private Long ownerId;
    private Long manager1Id;
    private Long receptionist1Id;

    @BeforeEach
    void chuanBiDuLieu() {
        clock.setVn(NOW_VN);
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "audit_logs",
                "staff",
                "members",
                "users");

        branch1Id = taoHoacLayChiNhanh("MIN_CN1", "Chi nhánh Min 1");
        branch2Id = taoHoacLayChiNhanh("MIN_CN2", "Chi nhánh Min 2");

        ownerId = taoTaiKhoan("owner.min@gym.vn", UserRole.SUPER_ADMIN);
        manager1Id = taoTaiKhoan("ql1.min@gym.vn", UserRole.BRANCH_MANAGER);
        receptionist1Id = taoTaiKhoan("lt1.min@gym.vn", UserRole.RECEPTIONIST);

        taoNhanVien(manager1Id, branch1Id, "Nguyễn Văn Quản");
        taoNhanVien(receptionist1Id, branch1Id, "Lê Thị Tân");
    }

    @AfterEach
    void donDuLieu() {
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "audit_logs",
                "staff",
                "members",
                "users");
        jdbc.update("DELETE FROM branches WHERE code IN ('MIN_CN1', 'MIN_CN2')");
    }

    @Test
    @DisplayName("TC-F12.3.2-01a: Đặt mức cảnh báo cập nhật min_quantity và tình trạng thành LOW")
    void tcF12_3_2_01a_setMinQuantityUpdatesStockStatus() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 18, 0);

        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.min@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": null, "productId": %d, "minQuantity": 24 }
                                """.formatted(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.branchId").value(branch1Id))
                .andExpect(jsonPath("$.quantity").value(18))
                .andExpect(jsonPath("$.minQuantity").value(24))
                .andExpect(jsonPath("$.stockStatus").value("LOW"));

        Integer minQty = jdbc.queryForObject(
                "SELECT min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch1Id,
                productId);
        assertThat(minQty).isEqualTo(24);
    }

    @Test
    @DisplayName("TC-F12.3.2-02a: Đặt mức cho sản phẩm chưa có dòng tồn tự tạo dòng quantity = 0, không ghi lịch sử/nhật ký")
    void tcF12_3_2_02a_setMinQuantityWhenInventoryMissing() throws Exception {
        Long productId = chenSanPham("KHAN", "Khăn tập", "cái", 50000, "ACTIVE");

        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.min@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "minQuantity": 10 }
                                """.formatted(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(0))
                .andExpect(jsonPath("$.minQuantity").value(10))
                .andExpect(jsonPath("$.stockStatus").value("OUT"));

        Map<String, Object> inv = jdbc.queryForMap(
                "SELECT quantity, min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                branch1Id,
                productId);
        assertThat(inv.get("quantity")).isEqualTo(0);
        assertThat(inv.get("min_quantity")).isEqualTo(10);

        Integer movementCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class);
        Integer auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);
        assertThat(movementCount).isZero();
        assertThat(auditCount).isZero();
    }

    @Test
    @DisplayName("TC-F12.3.2-03a: Biên mức cảnh báo: 0 và 100.000 trả 200; -1 và 100.001 trả 422")
    void tcF12_3_2_03a_minQuantityBoundaries() throws Exception {
        Long productId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150000, "ACTIVE");

        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.min@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "minQuantity": 0 }
                                """.formatted(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minQuantity").value(0));

        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.min@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "minQuantity": 100000 }
                                """.formatted(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minQuantity").value(100000));

        for (int badMin : List.of(-1, 100_001)) {
            mvc.perform(put("/api/v1/inventories/min-quantity")
                            .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.min@gym.vn", UserRole.BRANCH_MANAGER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "productId": %d, "minQuantity": %d }
                                    """.formatted(productId, badMin)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.detail").value("Mức cảnh báo phải từ 0 đến 100.000."));
        }
    }

    @Test
    @DisplayName("TC-F12.3.2-04a: Mức cảnh báo riêng từng chi nhánh khi chủ chuỗi đặt cho CN1 và CN2")
    void tcF12_3_2_04a_independentPerBranch() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");

        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.min@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": %d, "productId": %d, "minQuantity": 10 }
                                """.formatted(branch1Id, productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branchId").value(branch1Id))
                .andExpect(jsonPath("$.minQuantity").value(10));

        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.min@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": %d, "productId": %d, "minQuantity": 30 }
                                """.formatted(branch2Id, productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branchId").value(branch2Id))
                .andExpect(jsonPath("$.minQuantity").value(30));

        Integer min1 = jdbc.queryForObject(
                "SELECT min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch1Id,
                productId);
        Integer min2 = jdbc.queryForObject(
                "SELECT min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch2Id,
                productId);
        assertThat(min1).isEqualTo(10);
        assertThat(min2).isEqualTo(30);

        String body = """
                { "productId": %d, "minQuantity": 5 }
                """.formatted(productId);
        mvc.perform(put("/api/v1/inventories/min-quantity").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/inventories/min-quantity")
                        .header(HttpHeaders.AUTHORIZATION, bearer(receptionist1Id, "lt1.min@gym.vn", UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    private Long taoHoacLayChiNhanh(String code, String name) {
        List<Long> existing = jdbc.queryForList("SELECT id FROM branches WHERE code = ?", Long.class, code);
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        return jdbc.queryForObject(
                "INSERT INTO branches (code, name, address, phone, open_time, close_time, status) "
                        + "VALUES (?, ?, 'Hà Nội', '0900000000', '06:00', '22:00', 'ACTIVE') RETURNING id",
                Long.class,
                code,
                name);
    }

    private Long taoTaiKhoan(String email, UserRole role) {
        return jdbc.queryForObject(
                "INSERT INTO users (email, password_hash, role, status) VALUES (?, 'hash', ?, 'ACTIVE') RETURNING id",
                Long.class,
                email,
                role.name());
    }

    private void taoNhanVien(Long userId, Long branchId, String fullName) {
        jdbc.update(
                "INSERT INTO staff (user_id, branch_id, staff_code, full_name, phone) VALUES (?, ?, ?, ?, '0911111111')",
                userId,
                branchId,
                "NV-" + userId,
                fullName);
    }

    private Long chenSanPham(String sku, String name, String unit, int price, String status) {
        return jdbc.queryForObject(
                "INSERT INTO products (sku, name, unit, price, status) VALUES (?, ?, ?, ?, ?) RETURNING id",
                Long.class,
                sku,
                name,
                unit,
                price,
                status);
    }

    private void chenTonKho(Long branchId, Long productId, int quantity, int minQuantity) {
        jdbc.update(
                "INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) VALUES (?, ?, ?, ?, 0)",
                branchId,
                productId,
                quantity,
                minQuantity);
    }

    private String bearer(Long userId, String email, UserRole role) {
        return "Bearer " + JwtTestSupport.accessToken(userId, email, role);
    }
}
