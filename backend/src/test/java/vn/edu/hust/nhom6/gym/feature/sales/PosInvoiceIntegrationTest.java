package vn.edu.hust.nhom6.gym.feature.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử tích hợp API bán hàng tại quầy (POS) F12 (T039: TC-F12.5.1-01a đến 08a, 10a).
 * API 11 và 12 được cài đặt ở T041–T043.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PosInvoiceIntegrationTest {

    private static final LocalDateTime NOW_VN = LocalDateTime.of(2026, 12, 6, 10, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MutableClock clock;

    private Long branch1Id;
    private Long branch2Id;
    private Long ownerId;
    private Long manager1Id;
    private Long receptionist1Id;
    private Long trainer1Id;
    private Long member1UserId;

    @BeforeEach
    void chuanBiDuLieu() {
        clock.setVn(NOW_VN);
        DatabaseCleaner.truncate(
                jdbc,
                "stock_movements",
                "inventories",
                "products",
                "payments",
                "invoice_items",
                "invoices",
                "audit_logs",
                "staff",
                "members",
                "users");

        branch1Id = taoHoacLayChiNhanh("POS_CN1", "Chi nhánh POS 1");
        branch2Id = taoHoacLayChiNhanh("POS_CN2", "Chi nhánh POS 2");

        ownerId = taoTaiKhoan("owner.pos@gym.vn", UserRole.SUPER_ADMIN);
        manager1Id = taoTaiKhoan("ql1.pos@gym.vn", UserRole.BRANCH_MANAGER);
        receptionist1Id = taoTaiKhoan("lt1.pos@gym.vn", UserRole.RECEPTIONIST);
        trainer1Id = taoTaiKhoan("pt1.pos@gym.vn", UserRole.TRAINER);
        member1UserId = taoTaiKhoan("hv1.pos@gym.vn", UserRole.MEMBER);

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
                "payments",
                "invoice_items",
                "invoices",
                "audit_logs",
                "staff",
                "members",
                "users");
        jdbc.update("DELETE FROM branches WHERE code IN ('POS_CN1', 'POS_CN2')");
    }

    @Test
    @DisplayName("TC-F12.5.1-01a: Khách lẻ mua hàng tạo hóa đơn PENDING, member_id rỗng, tồn kho không đổi")
    void tcF12_5_1_01a_createPosInvoiceForWalkInCustomer() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);
        chenTonKho(branch1Id, gangId, 5, 2);

        String payload = objectMapper.writeValueAsString(Map.of(
                "items", List.of(
                        Map.of("productId", nuocId, "quantity", 2),
                        Map.of("productId", gangId, "quantity", 1))));

        MvcResult result = mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.invoiceId").isNumber())
                .andExpect(jsonPath("$.invoiceCode").isString())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].productId").value(nuocId))
                .andExpect(jsonPath("$.items[0].description").value("Nước suối 500ml"))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value(10_000))
                .andExpect(jsonPath("$.items[0].amount").value(20_000))
                .andExpect(jsonPath("$.items[0].discountAmount").value(0))
                .andExpect(jsonPath("$.items[1].productId").value(gangId))
                .andExpect(jsonPath("$.items[1].description").value("Găng tay"))
                .andExpect(jsonPath("$.items[1].quantity").value(1))
                .andExpect(jsonPath("$.items[1].unitPrice").value(150_000))
                .andExpect(jsonPath("$.items[1].amount").value(150_000))
                .andExpect(jsonPath("$.items[1].discountAmount").value(0))
                .andExpect(jsonPath("$.subtotal").value(170_000))
                .andExpect(jsonPath("$.discount").value(0))
                .andExpect(jsonPath("$.total").value(170_000))
                .andReturn();

        Long invoiceId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("invoiceId").asLong();

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT branch_id, member_id, source, status, subtotal, discount, total FROM invoices WHERE id = ?",
                invoiceId);
        assertThat(row.get("branch_id")).isEqualTo(branch1Id);
        assertThat(row.get("member_id")).isNull();
        assertThat(row.get("source")).isEqualTo("COUNTER");
        assertThat(row.get("status")).isEqualTo("PENDING");
        assertThat(row.get("subtotal")).isEqualTo(170_000);
        assertThat(row.get("discount")).isEqualTo(0);
        assertThat(row.get("total")).isEqualTo(170_000);

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(20);
        assertThat(layTonKho(branch1Id, gangId)).isEqualTo(5);
    }

    @Test
    @DisplayName("TC-F12.5.1-02a: Giá lấy từ server, bỏ qua unitPrice và total do client gửi")
    void tcF12_5_1_02a_ignoresClientUnitPriceAndTotal() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 0);

        String payload = """
                {
                  "items": [
                    { "productId": %d, "quantity": 2, "unitPrice": 1000, "amount": 2000 }
                  ],
                  "total": 2000,
                  "memberId": 999
                }
                """.formatted(nuocId);

        MvcResult result = mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].description").value("Nước suối 500ml"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(10_000))
                .andExpect(jsonPath("$.items[0].amount").value(20_000))
                .andExpect(jsonPath("$.total").value(20_000))
                .andReturn();

        Long invoiceId = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("invoiceId").asLong();
        Long memberId = jdbc.queryForObject("SELECT member_id FROM invoices WHERE id = ?", Long.class, invoiceId);
        assertThat(memberId).isNull();
    }

    @Test
    @DisplayName("TC-F12.5.1-03a: Không đủ hàng trả 422 đúng thông báo (có đơn vị, hết hàng, không có đơn vị)")
    void tcF12_5_1_03a_insufficientStockReturns422() throws Exception {
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        Long khanId = chenSanPham("KHAN", "Khăn tập", "cái", 50_000, "ACTIVE");
        Long binhId = chenSanPham("BINH-LAC", "Bình lắc", null, 80_000, "ACTIVE");
        chenTonKho(branch1Id, gangId, 5, 2);
        chenTonKho(branch1Id, khanId, 0, 2);
        chenTonKho(branch1Id, binhId, 3, 1);

        String token = bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST);

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", gangId, "quantity", 6))))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Sản phẩm Găng tay chỉ còn 5 đôi."));

        Integer countAfterFail = jdbc.queryForObject("SELECT COUNT(*) FROM invoices", Integer.class);
        assertThat(countAfterFail).isZero();

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", gangId, "quantity", 5))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(750_000));

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", khanId, "quantity", 1))))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Sản phẩm Khăn tập đã hết hàng."));

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", binhId, "quantity", 4))))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Sản phẩm Bình lắc chỉ còn 3."));
    }

    @Test
    @DisplayName("TC-F12.5.1-04a: Lập hóa đơn không giữ hàng, hai hóa đơn chờ cùng yêu cầu tồn hiện tại đều 201")
    void tcF12_5_1_04a_creatingPendingInvoiceDoesNotReserveStock() throws Exception {
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "ACTIVE");
        chenTonKho(branch1Id, gangId, 5, 2);

        String token = bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST);
        String body = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("productId", gangId, "quantity", 5))));

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        assertThat(layTonKho(branch1Id, gangId)).isEqualTo(5);
    }

    @Test
    @DisplayName("TC-F12.5.1-05a: Giỏ hàng sai (rỗng, số lượng 0/1000, trùng sản phẩm, 31 dòng) trả 400; không tồn tại 404")
    void tcF12_5_1_05a_invalidCartReturns400AndMissingProductReturns404() throws Exception {
        Long sp1 = chenSanPham("SP-01", "Sản phẩm 1", "cái", 10_000, "ACTIVE");
        chenTonKho(branch1Id, sp1, 1000, 0);

        String token = bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST);

        // Giỏ rỗng
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isBadRequest());

        // Phần tử null trong items
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[null]}"))
                .andExpect(status().isBadRequest());

        // Số lượng không phải số nguyên (1.5)
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":%d,\"quantity\":1.5}]}".formatted(sp1)))
                .andExpect(status().isBadRequest());

        // Số lượng 0
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", sp1, "quantity", 0))))))
                .andExpect(status().isBadRequest());

        // Số lượng 1000
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", sp1, "quantity", 1000))))))
                .andExpect(status().isBadRequest());

        // Trùng sản phẩm trên 2 dòng
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(
                                        Map.of("productId", sp1, "quantity", 1),
                                        Map.of("productId", sp1, "quantity", 2))))))
                .andExpect(status().isBadRequest());

        // 31 dòng sản phẩm
        List<Map<String, Object>> thirtyOneItems = new ArrayList<>();
        for (int i = 1; i <= 31; i++) {
            thirtyOneItems.add(Map.of("productId", sp1 + i, "quantity", 1));
        }
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("items", thirtyOneItems))))
                .andExpect(status().isBadRequest());

        // Sản phẩm không tồn tại → 404
        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", 999_999L, "quantity", 1))))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Sản phẩm không tồn tại trên hệ thống."));
    }

    @Test
    @DisplayName("TC-F12.5.1-06a: Sản phẩm ngừng bán trả 422 dù vẫn còn tồn kho")
    void tcF12_5_1_06a_inactiveProductReturns422() throws Exception {
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "INACTIVE");
        chenTonKho(branch1Id, gangId, 10, 0);

        mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", gangId, "quantity", 1))))))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.detail").value("Sản phẩm Găng tay đã ngừng bán."));
    }

    @Test
    @DisplayName("TC-F12.5.1-07a: Phân quyền POS: CC/HLV/HV trả 403, không token 401, QL chi nhánh 1 trả 201")
    void tcF12_5_1_07a_authorizationForPosApis() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 10, 0);
        String body = objectMapper.writeValueAsString(Map.of(
                "items", List.of(Map.of("productId", nuocId, "quantity", 1))));

        // Không token → 401
        mvc.perform(post("/api/v1/pos/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/pos/products"))
                .andExpect(status().isUnauthorized());

        // Chủ chuỗi, HLV, Hội viên → 403
        for (String forbiddenToken : List.of(
                bearer(ownerId, "owner.pos@gym.vn", UserRole.SUPER_ADMIN),
                bearer(trainer1Id, "pt1.pos@gym.vn", UserRole.TRAINER),
                bearer(member1UserId, "hv1.pos@gym.vn", UserRole.MEMBER))) {
            mvc.perform(post("/api/v1/pos/invoices")
                            .header(HttpHeaders.AUTHORIZATION, forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/pos/products")
                            .header(HttpHeaders.AUTHORIZATION, forbiddenToken))
                    .andExpect(status().isForbidden());
        }

        // Quản lý chi nhánh 1 → 201, thuộc chi nhánh 1
        MvcResult managerRes = mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, bearer(manager1Id, "ql1.pos@gym.vn", UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        Long invoiceId = objectMapper.readTree(managerRes.getResponse().getContentAsString())
                .get("invoiceId").asLong();
        Long savedBranchId = jdbc.queryForObject("SELECT branch_id FROM invoices WHERE id = ?", Long.class, invoiceId);
        assertThat(savedBranchId).isEqualTo(branch1Id);
    }

    @Test
    @DisplayName("TC-F12.5.1-08a: Danh sách hàng bán tại quầy chỉ hiện ACTIVE kèm số tồn chi nhánh mình và tìm theo q")
    void tcF12_5_1_08a_listSellableProductsWithBranchStock() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        Long khanId = chenSanPham("KHAN", "Khăn tập", "cái", 50_000, "ACTIVE");
        Long gangId = chenSanPham("GANG-TAY", "Găng tay", "đôi", 150_000, "INACTIVE");
        // Nước có tồn ở CN1 là 20, ở CN2 là 99
        chenTonKho(branch1Id, nuocId, 20, 5);
        chenTonKho(branch2Id, nuocId, 99, 5);
        // Khăn chưa có dòng tồn ở CN1 (coi như 0)
        // Găng tay ngừng bán (có tồn ở CN1 nhưng không được hiện)
        chenTonKho(branch1Id, gangId, 5, 1);

        String token = bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST);

        mvc.perform(get("/api/v1/pos/products")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].productId").value(khanId))
                .andExpect(jsonPath("$[0].sku").value("KHAN"))
                .andExpect(jsonPath("$[0].name").value("Khăn tập"))
                .andExpect(jsonPath("$[0].quantity").value(0))
                .andExpect(jsonPath("$[1].productId").value(nuocId))
                .andExpect(jsonPath("$[1].sku").value("NUOC-SUOI-500"))
                .andExpect(jsonPath("$[1].price").value(10_000))
                .andExpect(jsonPath("$[1].quantity").value(20));

        // Tìm theo q (không phân biệt hoa thường)
        mvc.perform(get("/api/v1/pos/products")
                        .param("q", "nuoc")
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].sku").value("NUOC-SUOI-500"));
    }

    @Test
    @DisplayName("TC-F12.5.1-10a: Hủy hóa đơn bán hàng chờ thanh toán không đổi tồn kho và không sinh stock_movements")
    void tcF12_5_1_10a_cancelPendingPosInvoiceDoesNotChangeStock() throws Exception {
        Long nuocId = chenSanPham("NUOC-SUOI-500", "Nước suối 500ml", "chai", 10_000, "ACTIVE");
        chenTonKho(branch1Id, nuocId, 20, 5);

        String token = bearer(receptionist1Id, "lt1.pos@gym.vn", UserRole.RECEPTIONIST);
        MvcResult createRes = mvc.perform(post("/api/v1/pos/invoices")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("productId", nuocId, "quantity", 2))))))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        Long invoiceId = created.get("invoiceId").asLong();

        mvc.perform(put("/api/v1/invoices/{id}/cancel", invoiceId)
                        .header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(layTonKho(branch1Id, nuocId)).isEqualTo(20);
        Integer movementCount = jdbc.queryForObject("SELECT COUNT(*) FROM stock_movements", Integer.class);
        assertThat(movementCount).isZero();
    }

    private Long taoHoacLayChiNhanh(String code, String name) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM branches WHERE code = ?", Long.class, code);
        if (!ids.isEmpty()) {
            return ids.getFirst();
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

    private int layTonKho(Long branchId, Long productId) {
        Integer qty = jdbc.queryForObject(
                "SELECT quantity FROM inventories WHERE branch_id = ? AND product_id = ?",
                Integer.class,
                branchId,
                productId);
        return qty == null ? 0 : qty;
    }

    private String bearer(Long userId, String email, UserRole role) {
        return "Bearer " + JwtTestSupport.accessToken(userId, email, role);
    }
}
