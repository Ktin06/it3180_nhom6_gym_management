package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
 * Kiểm thử tích hợp API danh mục sản phẩm F12 (T011: TC-F12.1.1-01a đến 10a, trừ 05a ở T049).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ProductIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 9, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long branchId;
    private Long ownerId;
    private Long managerId;
    private Long receptionistId;
    private Long trainerId;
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

        branchId = taoHoacLayChiNhanh("PRD_CN1", "Chi nhánh Sản phẩm 1");

        ownerId = taoTaiKhoan("owner.prd@gym.vn", UserRole.SUPER_ADMIN);
        managerId = taoTaiKhoan("ql.prd@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistId = taoTaiKhoan("lt.prd@gym.vn", UserRole.RECEPTIONIST);
        trainerId = taoTaiKhoan("hlv.prd@gym.vn", UserRole.TRAINER);
        memberUserId = taoTaiKhoan("hv.prd@gym.vn", UserRole.MEMBER);

        taoNhanVien(managerId, branchId, "Quản lý Kho");
        taoNhanVien(receptionistId, branchId, "Lễ tân Kho");
        taoNhanVien(trainerId, branchId, "HLV Kho");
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
        jdbc.update("DELETE FROM branches WHERE code = 'PRD_CN1'");
    }

    @Test
    @DisplayName("TC-F12.1.1-01a: Chủ chuỗi tạo sản phẩm hợp lệ trả 201, chuẩn hóa SKU in hoa, chưa có dòng inventories")
    void tcF12_1_1_01a_createProductValid() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "sku": "nuoc-suoi-500", "name": "Nước suối 500ml", "unit": "chai", "price": 10000 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.sku").value("NUOC-SUOI-500"))
                .andExpect(jsonPath("$.name").value("Nước suối 500ml"))
                .andExpect(jsonPath("$.unit").value("chai"))
                .andExpect(jsonPath("$.price").value(10000))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        Integer productCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM products WHERE sku = 'NUOC-SUOI-500' AND status = 'ACTIVE'", Integer.class);
        Integer invCount = jdbc.queryForObject("SELECT COUNT(*) FROM inventories", Integer.class);
        assertThat(productCount).isEqualTo(1);
        assertThat(invCount).isZero();
    }

    @Test
    @DisplayName("TC-F12.1.1-02a: Tạo sản phẩm trùng SKU (khác hoa thường, có khoảng trắng, kể cả đã ngừng bán) trả 409")
    void tcF12_1_1_02a_duplicateSkuReturns409() throws Exception {
        Long id = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "INACTIVE");
        assertThat(id).isNotNull();

        mvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "sku": " Nuoc-Suoi-500 ", "name": "Nước khác", "unit": "chai", "price": 12000 }
                                """))
                .andExpect(status().isConflict());

        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM products", Integer.class);
        assertThat(count).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F12.1.1-03a: Mã hàng rỗng, có dấu, có khoảng trắng giữa, hoặc dài 51 ký tự trả 400")
    void tcF12_1_1_03a_invalidSkuFormatReturns400() throws Exception {
        String longSku = "A".repeat(51);
        for (String badSku : List.of("", "   ", "NƯỚC", "NUOC 500", longSku)) {
            mvc.perform(post("/api/v1/products")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "sku": "%s", "name": "Sản phẩm", "unit": "cái", "price": 10000 }
                                    """.formatted(badSku)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("TC-F12.1.1-04a: Biên giá bán: 0 và 100.000.000 trả 201; -1 và 100.000.001 trả 422")
    void tcF12_1_1_04a_priceBoundaries() throws Exception {
        mvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "sku": "QUA-TANG", "name": "Quà tặng", "unit": "cái", "price": 0 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(0));

        mvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "sku": "MAY-CHAY", "name": "Phụ kiện cao cấp", "unit": "bộ", "price": 100000000 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(100000000));

        for (int badPrice : List.of(-1, 100_000_001)) {
            mvc.perform(post("/api/v1/products")
                            .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "sku": "GIA-SAI-%d", "name": "Giá sai", "unit": "cái", "price": %d }
                                    """.formatted(Math.abs(badPrice), badPrice)))
                    .andExpect(status().isUnprocessableEntity());
        }

        mvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "sku": "GIA-THAP-PHAN", "name": "Giá thập phân", "unit": "cái", "price": 10000.9 }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F12.1.1-06a: Sửa sản phẩm bỏ qua sku và status nếu gửi kèm")
    void tcF12_1_1_06a_updateIgnoresSkuAndStatus() throws Exception {
        Long id = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");

        mvc.perform(put("/api/v1/products/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "sku": "NUOC-500", "status": "INACTIVE", "name": "Nước suối mới", "unit": "chai", "price": 12000 }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("NUOC-SUOI-500"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.name").value("Nước suối mới"))
                .andExpect(jsonPath("$.price").value(12000));
    }

    @Test
    @DisplayName("TC-F12.1.1-07a: Ngừng bán và mở bán lại giữ nguyên tồn kho")
    void tcF12_1_1_07a_deactivateAndActivatePreservesInventory() throws Exception {
        Long id = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150000, "ACTIVE");
        jdbc.update(
                "INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version) VALUES (?, ?, 5, 2, 0)",
                branchId,
                id);

        mvc.perform(put("/api/v1/products/{id}/deactivate", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        Integer qtyAfterDeactivate = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                id);
        assertThat(qtyAfterDeactivate).isEqualTo(5);

        mvc.perform(put("/api/v1/products/{id}/activate", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("TC-F12.1.1-08a: Ngừng bán hai lần hoặc mở bán hai lần trả 422")
    void tcF12_1_1_08a_duplicateStatusTransitionReturns422() throws Exception {
        Long inactiveId = chenSanPham("NGUNG-ROI", "Sản phẩm ngừng", "cái", 20000, "INACTIVE");
        Long activeId = chenSanPham("DANG-BAN", "Sản phẩm đang bán", "cái", 20000, "ACTIVE");

        mvc.perform(put("/api/v1/products/{id}/deactivate", inactiveId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Sản phẩm đã ở trạng thái này."));

        mvc.perform(put("/api/v1/products/{id}/activate", activeId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Sản phẩm đã ở trạng thái này."));
    }

    @Test
    @DisplayName("TC-F12.1.1-09a: Phân quyền API 1-4: không token 401; QL/LT/HLV/HV bị 403; QL gọi API 1-4 đều 403")
    void tcF12_1_1_09a_authorizationForProducts() throws Exception {
        Long existingId = chenSanPham("NUOC-TEST", "Nước test", "chai", 10000, "ACTIVE");
        String body = """
                { "sku": "SP-MOI", "name": "SP mới", "unit": "chai", "price": 10000 }
                """;

        mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        for (Map.Entry<Long, UserRole> caller : List.of(
                Map.entry(managerId, UserRole.BRANCH_MANAGER),
                Map.entry(receptionistId, UserRole.RECEPTIONIST),
                Map.entry(trainerId, UserRole.TRAINER),
                Map.entry(memberUserId, UserRole.MEMBER))) {
            mvc.perform(post("/api/v1/products")
                            .header(HttpHeaders.AUTHORIZATION, bearer(caller.getKey(), "u@gym.vn", caller.getValue()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isForbidden());
        }

        String managerToken = bearer(managerId, "ql.prd@gym.vn", UserRole.BRANCH_MANAGER);
        mvc.perform(put("/api/v1/products/{id}", existingId)
                        .header(HttpHeaders.AUTHORIZATION, managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Đổi tên", "unit": "chai", "price": 99000 }
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/products/{id}/deactivate", existingId)
                        .header(HttpHeaders.AUTHORIZATION, managerToken))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/products/{id}/activate", existingId)
                        .header(HttpHeaders.AUTHORIZATION, managerToken))
                .andExpect(status().isForbidden());

        String nameInDb = jdbc.queryForObject("SELECT name FROM products WHERE id = ?", String.class, existingId);
        assertThat(nameInDb).isEqualTo("Nước test");
    }

    @Test
    @DisplayName("TC-F12.1.1-10a: Đổi giá ghi nhật ký UPDATE chỉ trường giá; ngừng bán ghi DEACTIVATE")
    void tcF12_1_1_10a_auditLogsOnUpdatePriceAndDeactivate() throws Exception {
        Long id = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");

        mvc.perform(put("/api/v1/products/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "Nước suối 500ml", "unit": "chai", "price": 12000 }
                                """))
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1/products/{id}/deactivate", id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.prd@gym.vn", UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk());

        Map<String, Object> updateLog = jdbc.queryForMap(
                "SELECT action, entity, entity_id, branch_id, old_value::text AS old_val, new_value::text AS new_val "
                        + "FROM audit_logs WHERE entity = 'products' AND entity_id = ? AND action = 'UPDATE'",
                id);
        assertThat(updateLog.get("branch_id")).isNull();
        assertThat((String) updateLog.get("old_val")).contains("\"price\"").contains("10000").doesNotContain("name");
        assertThat((String) updateLog.get("new_val")).contains("\"price\"").contains("12000").doesNotContain("name");

        Integer deactivateCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE entity = 'products' AND entity_id = ? AND action = 'DEACTIVATE'",
                Integer.class,
                id);
        assertThat(deactivateCount).isEqualTo(1);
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

    private String bearer(Long userId, String email, UserRole role) {
        return "Bearer " + JwtTestSupport.accessToken(userId, email, role);
    }
}
