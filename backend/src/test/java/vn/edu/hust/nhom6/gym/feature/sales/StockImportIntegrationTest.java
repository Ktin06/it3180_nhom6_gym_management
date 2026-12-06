package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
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
 * Kiểm thử tích hợp API nhập hàng F12 (T016: TC-F12.2.1-01a đến 06a).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class StockImportIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 10, 0);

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
    private Long trainer1Id;
    private Long memberUserId;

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

        branch1Id = taoHoacLayChiNhanh("IMP_CN1", "Chi nhánh Nhập 1");
        branch2Id = taoHoacLayChiNhanh("IMP_CN2", "Chi nhánh Nhập 2");

        ownerId = taoTaiKhoan("owner.imp@gym.vn", UserRole.SUPER_ADMIN);
        manager1Id = taoTaiKhoan("ql1.imp@gym.vn", UserRole.BRANCH_MANAGER);
        receptionist1Id = taoTaiKhoan("lt1.imp@gym.vn", UserRole.RECEPTIONIST);
        trainer1Id = taoTaiKhoan("hlv1.imp@gym.vn", UserRole.TRAINER);
        memberUserId = taoTaiKhoan("hv1.imp@gym.vn", UserRole.MEMBER);

        taoNhanVien(manager1Id, branch1Id, "Nguyễn Văn Quản");
        taoNhanVien(receptionist1Id, branch1Id, "Lê Thị Tân");
        taoNhanVien(trainer1Id, branch1Id, "Trần Văn Huấn");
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
        jdbc.update("DELETE FROM branches WHERE code IN ('IMP_CN1', 'IMP_CN2')");
    }

    @Test
    @DisplayName("TC-F12.2.1-01a: Nhập lần đầu tạo dòng tồn inventories và dòng IN trong stock_movements")
    void tcF12_2_1_01a_firstImportCreatesInventoryAndMovement() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": null, "productId": %d, "quantity": 48, "unitCost": 6000, "note": "Nhập lô đầu tháng" }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchId").value(branch1Id))
                .andExpect(jsonPath("$.productId").value(productId))
                .andExpect(jsonPath("$.productName").value("Nước suối 500ml"))
                .andExpect(jsonPath("$.type").value("IN"))
                .andExpect(jsonPath("$.quantity").value(48))
                .andExpect(jsonPath("$.signedQuantity").value(48))
                .andExpect(jsonPath("$.unitCost").value(6000))
                .andExpect(jsonPath("$.createdBy").value(manager1Id))
                .andExpect(jsonPath("$.createdByName").value("Nguyễn Văn Quản"))
                .andExpect(jsonPath("$.quantityAfter").value(48));

        Map<String, Object> inv = jdbc.queryForMap(
                "SELECT quantity, min_quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                branch1Id,
                productId);
        assertThat(inv.get("quantity")).isEqualTo(48);
        assertThat(inv.get("min_quantity")).isEqualTo(0);

        Integer moveCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM stock_movements WHERE branch_id = ? AND product_id = ? AND type = 'IN' AND quantity = 48 AND unit_cost = 6000 AND created_by = ?",
                Integer.class,
                branch1Id,
                productId,
                manager1Id);
        assertThat(moveCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F12.2.1-02a: Nhập thêm cộng dồn vào tồn hiện có, unitCost có thể rỗng")
    void tcF12_2_1_02a_subsequentImportAccumulatesWithoutUnitCost() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 10, 0);

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 24 }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityAfter").value(34))
                .andExpect(jsonPath("$.unitCost").value(nullValue()));

        Integer qty = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch1Id,
                productId);
        assertThat(qty).isEqualTo(34);
    }

    @Test
    @DisplayName("TC-F12.2.1-03a: Biên số lượng nhập: 1 và 100.000 trả 201; 0 và 100.001 trả 422 và tồn không đổi")
    void tcF12_2_1_03a_quantityBoundaries() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 5, 0);

        for (int badQty : List.of(0, 100_001)) {
            mvc.perform(post("/api/v1/inventories/imports")
                            .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "productId": %d, "quantity": %d }
                                    """.formatted(productId, badQty)))
                    .andExpect(status().isUnprocessableEntity());
        }

        Integer qtyBeforeValid = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branch1Id,
                productId);
        assertThat(qtyBeforeValid).isEqualTo(5);

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 1 }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityAfter").value(6));

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 100000 }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantityAfter").value(100006));

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 1, "unitCost": -1 }
                                """.formatted(productId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Giá nhập không được âm."));

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 1, "unitCost": 150000000 }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.unitCost").value(150000000));
    }

    @Test
    @DisplayName("TC-F12.2.1-04a: Nhập sản phẩm đã ngừng bán trả 422")
    void tcF12_2_1_04a_inactiveProductReturns422() throws Exception {
        Long productId = chenSanPham("BANH-PROTEIN", "Bánh Protein", "cái", 35000, "INACTIVE");

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 10 }
                                """.formatted(productId)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Sản phẩm đã ngừng bán, không nhập thêm hàng."));
    }

    @Test
    @DisplayName("TC-F12.2.1-05a: Phạm vi chi nhánh: QL bị bỏ qua branchId; CC dùng branchId truyền vào, thiếu branchId trả 400")
    void tcF12_2_1_05a_branchScope() throws Exception {
        Long productId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150000, "ACTIVE");

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.imp@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": %d, "productId": %d, "quantity": 5 }
                                """.formatted(branch2Id, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchId").value(branch1Id));

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.imp@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "branchId": %d, "productId": %d, "quantity": 7 }
                                """.formatted(branch2Id, productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.branchId").value(branch2Id));

        mvc.perform(post("/api/v1/inventories/imports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.imp@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "productId": %d, "quantity": 3 }
                                """.formatted(productId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F12.2.1-06a: Phân quyền nhập hàng: không token 401; LT/HLV/HV bị 403")
    void tcF12_2_1_06a_authorization() throws Exception {
        Long productId = chenSanPham("KHAN", "Khăn tập", "cái", 50000, "ACTIVE");
        String body = """
                { "productId": %d, "quantity": 10 }
                """.formatted(productId);

        mvc.perform(post("/api/v1/inventories/imports").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        for (Map.Entry<Long, UserRole> caller : List.of(
                Map.entry(receptionist1Id, UserRole.RECEPTIONIST),
                Map.entry(trainer1Id, UserRole.TRAINER),
                Map.entry(memberUserId, UserRole.MEMBER))) {
            mvc.perform(post("/api/v1/inventories/imports")
                            .header(HttpHeaders.AUTHORIZATION, bearer(caller.getKey(), "u@gym.vn", caller.getValue()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isForbidden());
        }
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
