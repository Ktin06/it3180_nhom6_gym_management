package vn.edu.hust.nhom6.gym.feature.sales;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp API tồn kho, tóm tắt cần nhập và lịch sử kho F12 (T025: TC-F12.4.1-01a đến 07a).
 * API 5, 6, 10 được cài đặt ở T027.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class InventoryQueryIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 3, 14, 0);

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
                "invoice_items",
                "invoices",
                "audit_logs",
                "staff",
                "members",
                "users");

        branch1Id = taoHoacLayChiNhanh("QRY_CN1", "Chi nhánh Query 1");
        branch2Id = taoHoacLayChiNhanh("QRY_CN2", "Chi nhánh Query 2");

        ownerId = taoTaiKhoan("owner.qry@gym.vn", UserRole.SUPER_ADMIN);
        manager1Id = taoTaiKhoan("ql1.qry@gym.vn", UserRole.BRANCH_MANAGER);
        receptionist1Id = taoTaiKhoan("lt1.qry@gym.vn", UserRole.RECEPTIONIST);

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
                "invoice_items",
                "invoices",
                "audit_logs",
                "staff",
                "members",
                "users");
        jdbc.update("DELETE FROM branches WHERE code IN ('QRY_CN1', 'QRY_CN2')");
    }

    @Test
    @DisplayName("TC-F12.4.1-01a: Tình trạng tồn OK/LOW/OUT gồm sản phẩm chưa có dòng tồn và biên bằng mức")
    void tcF12_4_1_01a_stockStatusMappingAndMissingInventory() throws Exception {
        Long a = chenSanPham("SP-A", "Sản phẩm A", "cái", 10000, "ACTIVE");
        Long b = chenSanPham("SP-B", "Sản phẩm B", "cái", 10000, "ACTIVE");
        Long c = chenSanPham("SP-C", "Sản phẩm C", "cái", 10000, "ACTIVE");
        Long d = chenSanPham("SP-D", "Sản phẩm D", "cái", 10000, "ACTIVE");
        chenSanPham("SP-E", "Sản phẩm E", "cái", 10000, "ACTIVE");
        Long f = chenSanPham("SP-F", "Sản phẩm F", "cái", 10000, "INACTIVE");

        chenTonKho(branch1Id, a, 30, 10);
        chenTonKho(branch1Id, b, 9, 10);
        chenTonKho(branch1Id, c, 10, 10);
        chenTonKho(branch1Id, d, 0, 0);
        chenTonKho(branch1Id, f, 2, 5);

        mvc.perform(get("/api/v1/inventories")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-A')].stockStatus").value("OK"))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-B')].stockStatus").value("LOW"))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-C')].stockStatus").value("OK"))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-D')].stockStatus").value("OUT"))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-E')].quantity").value(0))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-E')].stockStatus").value("OUT"))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-F')].productStatus").value("INACTIVE"))
                .andExpect(jsonPath("$.content[?(@.sku=='SP-F')].stockStatus").value("LOW"));
    }

    @Test
    @DisplayName("TC-F12.4.1-02a: Summary chỉ đếm sản phẩm ACTIVE cần nhập; lọc stockStatus=LOW,OUT")
    void tcF12_4_1_02a_summaryExcludesInactiveAndFilterLowOut() throws Exception {
        Long a = chenSanPham("SP-A", "Sản phẩm A", "cái", 10000, "ACTIVE");
        Long b = chenSanPham("SP-B", "Sản phẩm B", "cái", 10000, "ACTIVE");
        Long d = chenSanPham("SP-D", "Sản phẩm D", "cái", 10000, "ACTIVE");
        chenSanPham("SP-E", "Sản phẩm E", "cái", 10000, "ACTIVE");
        Long f = chenSanPham("SP-F", "Sản phẩm F", "cái", 10000, "INACTIVE");

        chenTonKho(branch1Id, a, 30, 10);
        chenTonKho(branch1Id, b, 9, 10);
        chenTonKho(branch1Id, d, 0, 0);
        chenTonKho(branch1Id, f, 2, 5);

        mvc.perform(get("/api/v1/inventories/summary")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branchId").value(branch1Id))
                .andExpect(jsonPath("$.lowCount").value(1))
                .andExpect(jsonPath("$.outCount").value(2))
                .andExpect(jsonPath("$.needRestockCount").value(3));

        mvc.perform(get("/api/v1/inventories")
                        .param("stockStatus", "LOW", "OUT")
                        .param("productStatus", "ACTIVE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    @DisplayName("TC-F12.4.1-03a: Tìm theo một phần mã hàng hoặc tên có dấu không phân biệt hoa thường")
    void tcF12_4_1_03a_searchBySkuOrVietnameseName() throws Exception {
        chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        chenSanPham("GANG-TAY", "Găng tay", "đôi", 150000, "ACTIVE");

        mvc.perform(get("/api/v1/inventories")
                        .param("q", "nuoc")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].sku").value("NUOC-SUOI-500"));

        mvc.perform(get("/api/v1/inventories")
                        .param("q", "găng")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].sku").value("GANG-TAY"));

        chenSanPham("KHAN_50", "Khăn 50%", "cái", 50000, "ACTIVE");
        mvc.perform(get("/api/v1/inventories")
                        .param("q", "_")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].sku").value("KHAN_50"));

        mvc.perform(get("/api/v1/inventories")
                        .param("q", "%")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].sku").value("KHAN_50"));
    }

    @Test
    @DisplayName("TC-F12.4.1-04a: Lịch sử kho sắp mới nhất trước, kèm mã hóa đơn và người thao tác")
    void tcF12_4_1_04a_movementsHistoryNewestFirst() throws Exception {
        Long productId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10000, "ACTIVE");
        Long invoiceId = chenHoaDon(branch1Id, "HD000120", manager1Id);

        OffsetDateTime t1 = OffsetDateTime.of(2026, 12, 1, 2, 0, 0, 0, ZoneOffset.UTC);
        OffsetDateTime t2 = OffsetDateTime.of(2026, 12, 2, 2, 0, 0, 0, ZoneOffset.UTC);
        OffsetDateTime t3 = OffsetDateTime.of(2026, 12, 2, 3, 0, 0, 0, ZoneOffset.UTC);

        chenBienDong(branch1Id, productId, null, manager1Id, "IN", 48, 6000, "Nhập đầu tháng", t1);
        chenBienDong(branch1Id, productId, invoiceId, manager1Id, "OUT", 3, null, null, t2);
        chenBienDong(branch1Id, productId, null, manager1Id, "ADJUST", -2, null, "Vỡ 2 chai", t3);

        mvc.perform(get("/api/v1/inventories/movements")
                        .param("productId", String.valueOf(productId))
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].type").value("ADJUST"))
                .andExpect(jsonPath("$.content[0].signedQuantity").value(-2))
                .andExpect(jsonPath("$.content[0].note").value("Vỡ 2 chai"))
                .andExpect(jsonPath("$.content[0].createdByName").value("Nguyễn Văn Quản"))
                .andExpect(jsonPath("$.content[1].type").value("OUT"))
                .andExpect(jsonPath("$.content[1].signedQuantity").value(-3))
                .andExpect(jsonPath("$.content[1].invoiceCode").value("HD000120"))
                .andExpect(jsonPath("$.content[2].type").value("IN"))
                .andExpect(jsonPath("$.content[2].unitCost").value(6000));
    }

    @Test
    @DisplayName("TC-F12.4.1-05a: Phạm vi chi nhánh: QL bỏ qua branchId; CC xem chi nhánh chỉ định")
    void tcF12_4_1_05a_branchScope() throws Exception {
        Long productId = chenSanPham("SP-X", "Sản phẩm X", "cái", 10000, "ACTIVE");
        chenTonKho(branch1Id, productId, 10, 0);
        chenTonKho(branch2Id, productId, 50, 0);

        mvc.perform(get("/api/v1/inventories")
                        .param("branchId", String.valueOf(branch2Id))
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].branchId").value(branch1Id))
                .andExpect(jsonPath("$.content[0].quantity").value(10));

        mvc.perform(get("/api/v1/inventories")
                        .param("branchId", String.valueOf(branch2Id))
                        .header(HttpHeaders.AUTHORIZATION, bearer(ownerId, "owner.qry@gym.vn", UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].branchId").value(branch2Id))
                .andExpect(jsonPath("$.content[0].quantity").value(50));
    }

    @Test
    @DisplayName("TC-F12.4.1-06a: Lễ tân gọi API tồn kho, summary và lịch sử kho đều bị 403")
    void tcF12_4_1_06a_receptionistForbidden() throws Exception {
        Long productId = chenSanPham("SP-X", "Sản phẩm X", "cái", 10000, "ACTIVE");
        String token = bearer(receptionist1Id, "lt1.qry@gym.vn", UserRole.RECEPTIONIST);

        mvc.perform(get("/api/v1/inventories").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/inventories/summary").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/inventories/movements")
                        .param("productId", String.valueOf(productId))
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F12.4.1-07a: Lọc lịch sử sai khoảng ngày (fromDate > toDate) hoặc size ngoài 1-100 trả 400")
    void tcF12_4_1_07a_invalidMovementFiltersReturn400() throws Exception {
        Long productId = chenSanPham("SP-X", "Sản phẩm X", "cái", 10000, "ACTIVE");
        String token = bearer(manager1Id, "ql1.qry@gym.vn", UserRole.BRANCH_MANAGER);

        mvc.perform(get("/api/v1/inventories/movements")
                        .param("productId", String.valueOf(productId))
                        .param("fromDate", "2026-12-10")
                        .param("toDate", "2026-12-01")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/inventories/movements")
                        .param("productId", String.valueOf(productId))
                        .param("size", "101")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isBadRequest());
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

    private Long chenHoaDon(Long branchId, String code, Long createdBy) {
        return jdbc.queryForObject(
                "INSERT INTO invoices (branch_id, code, created_by, source, subtotal, discount, total, status) "
                        + "VALUES (?, ?, ?, 'COUNTER', 30000, 0, 30000, 'PAID') RETURNING id",
                Long.class,
                branchId,
                code,
                createdBy);
    }

    private void chenBienDong(
            Long branchId,
            Long productId,
            Long invoiceId,
            Long createdBy,
            String type,
            int quantity,
            Integer unitCost,
            String note,
            OffsetDateTime createdAt) {
        jdbc.update(
                "INSERT INTO stock_movements (branch_id, product_id, invoice_id, created_by, type, quantity, unit_cost, note, created_at, updated_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                branchId,
                productId,
                invoiceId,
                createdBy,
                type,
                quantity,
                unitCost,
                note,
                createdAt,
                createdAt);
    }

    private String bearer(Long userId, String email, UserRole role) {
        return "Bearer " + JwtTestSupport.accessToken(userId, email, role);
    }
}
