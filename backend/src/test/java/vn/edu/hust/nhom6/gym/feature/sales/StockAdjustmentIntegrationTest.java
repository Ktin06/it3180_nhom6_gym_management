package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * Kiểm thử tích hợp API điều chỉnh kho F12 (T020: TC-F12.3.1-01a đến 06a, -08a; -07a ở T050).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class StockAdjustmentIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 11, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branch1Id;
    private Long branch2Id;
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

        branch1Id = taoHoacLayChiNhanh("ADJ_CN1", "Chi nhánh Điều chỉnh 1");
        branch2Id = taoHoacLayChiNhanh("ADJ_CN2", "Chi nhánh Điều chỉnh 2");

        manager1Id = taoTaiKhoan("ql1.adj@gym.vn", UserRole.BRANCH_MANAGER);
        receptionist1Id = taoTaiKhoan("lt1.adj@gym.vn", UserRole.RECEPTIONIST);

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
        jdbc.update("DELETE FROM branches WHERE code IN ('ADJ_CN1', 'ADJ_CN2')");
    }

    @Test
    @DisplayName("TC-F12.3.1-01a: Điều chỉnh giảm hợp lệ cập nhật tồn và tạo dòng ADJUST")
    void tcF12_3_1_01a_adjustDecrease() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 20, 5);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": null, "productId": %d, "change": -2, "note": "Vỡ 2 chai" }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ADJUST"))
                .andExpect(jsonPath("$.quantity").value(-2))
                .andExpect(jsonPath("$.signedQuantity").value(-2))
                .andExpect(jsonPath("$.note").value("Vỡ 2 chai"))
                .andExpect(jsonPath("$.quantityAfter").value(18));

        Integer qty = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch1Id,
                productId);
        assertThat(qty).isEqualTo(18);
    }

    @Test
    @DisplayName("TC-F12.3.1-02a: Điều chỉnh tăng hợp lệ cộng tồn và ghi ADJUST dương")
    void tcF12_3_1_02a_adjustIncrease() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 18, 5);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": 3, "note": "Đếm sót" }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(3))
                .andExpect(jsonPath("$.signedQuantity").value(3))
                .andExpect(jsonPath("$.quantityAfter").value(21));
    }

    @Test
    @DisplayName("TC-F12.3.1-03a: Biên tồn âm: -6 trên tồn 5 trả 422, -5 trả 201 và tồn về 0")
    void tcF12_3_1_03a_negativeResultBoundary() throws Exception {
        Long productId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150000, "ACTIVE");
        chenTonKho(branch1Id, productId, 5, 2);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": -6, "note": "Kiểm kê thiếu" }
                                """.formatted(productId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: 5."));

        Integer stillFive = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch1Id,
                productId);
        assertThat(stillFive).isEqualTo(5);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": -5, "note": "Xuất hủy hết" }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityAfter").value(0));
    }

    @Test
    @DisplayName("TC-F12.3.1-04a: Số chênh lệch bằng 0 trả 422; thiếu lý do hoặc chỉ khoảng trắng trả 400")
    void tcF12_3_1_04a_zeroChangeAndBlankNote() throws Exception {
        Long productId = chenSanPham("KHAN", "Khăn tập", "cái", 50000, "ACTIVE");
        chenTonKho(branch1Id, productId, 5, 0);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": 0, "note": "Kiểm kê" }
                                """.formatted(productId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Số lượng điều chỉnh phải khác 0."));

        for (String badNote : List.of("", "   ")) {
            mvc.perform(post("/api/v1/inventories/adjustments")
                            .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "productId": %d, "change": -1, "note": "%s" }
                                    """.formatted(productId, badNote)))
                    .andExpect(status().isBadRequest());
        }

        for (int outOfRange : List.of(-100_001, 100_001)) {
            mvc.perform(post("/api/v1/inventories/adjustments")
                            .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "productId": %d, "change": %d, "note": "Vượt giới hạn" }
                                    """.formatted(productId, outOfRange)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.detail").value("Số lượng điều chỉnh vượt giới hạn cho phép."));
        }
    }

    @Test
    @DisplayName("TC-F12.3.1-05a: Cho phép điều chỉnh sản phẩm đã ngừng bán")
    void tcF12_3_1_05a_inactiveProductAllowed() throws Exception {
        Long productId = chenSanPham("BANH-CU", "Bánh cũ", "cái", 20000, "INACTIVE");
        chenTonKho(branch1Id, productId, 4, 0);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": -4, "note": "Thanh lý hàng tồn" }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityAfter").value(0));
    }

    @Test
    @DisplayName("TC-F12.3.1-06a: Ghi nhật ký ADJUST_STOCK với old_value và new_value")
    void tcF12_3_1_06a_auditLogRecorded() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        Long invId = chenTonKho(branch1Id, productId, 20, 0);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": -2, "note": "Vỡ 2 chai" }
                                """.formatted(productId)))
                .andExpect(status().isCreated());

        Map<String, Object> log = jdbc.queryForMap(
                "SELECT action, entity, entity_id, branch_id, old_value::text AS old_val, new_value::text AS new_val "
                        + "FROM audit_logs WHERE entity = 'inventories' AND entity_id = ? AND action = 'ADJUST_STOCK'",
                invId);
        assertThat(log.get("branch_id")).isEqualTo(branch1Id);
        assertThat((String) log.get("old_val")).contains("\"quantity\"").contains("20");
        assertThat((String) log.get("new_val"))
                .contains("\"quantity\"")
                .contains("18")
                .contains("\"change\"")
                .contains("-2")
                .contains("Vỡ 2 chai");
    }

    @Test
    @DisplayName("TC-F12.3.1-08a: Phạm vi và phân quyền: QL gửi branchId khác vẫn áp chi nhánh mình; LT bị 403")
    void tcF12_3_1_08a_scopeAndAuthorization() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 10, 0);

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.adj@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": %d, "productId": %d, "change": -1, "note": "Hỏng" }
                                """.formatted(branch2Id, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchId").value(branch1Id))
                .andExpect(jsonPath("$.quantityAfter").value(9));

        mvc.perform(post("/api/v1/inventories/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(receptionist1Id, "lt1.adj@gym.vn", UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "change": -1, "note": "Hỏng" }
                                """.formatted(productId)))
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

    private Long chenTonKho(Long branchId, Long productId, int quantity, int minQuantity) {
        return jdbc.queryForObject(
                "INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) "
                        + "VALUES (?, ?, ?, ?, 0) RETURNING id",
                Long.class,
                branchId,
                productId,
                quantity,
                minQuantity);
    }

    private String bearer(Long userId, String email, UserRole role) {
        return "Bearer " + JwtTestSupport.accessToken(userId, email, role);
    }
}
