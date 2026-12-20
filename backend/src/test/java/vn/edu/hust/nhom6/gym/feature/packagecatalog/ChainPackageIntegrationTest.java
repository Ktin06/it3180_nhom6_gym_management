package vn.edu.hust.nhom6.gym.feature.packagecatalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.repository.PackageRepository;

/** Kiểm thử tích hợp gói toàn chuỗi ở danh mục (US-F18.6.1, T029). */
@SpringBootTest(properties = "app.scheduling.enabled=false")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ChainPackageIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired JsonMapper json;
    @MockitoSpyBean PackageRepository packageRepository;

    Long cn01;
    Long cn02;
    Long cn03Inactive;
    Long ownerId;
    Long managerCn01Id;
    Long receptionistCn01Id;
    Long receptionistCn02Id;

    @BeforeEach
    void setUp() {
        DatabaseCleaner.truncate(
            jdbc, "audit_logs", "payments", "invoice_items", "invoices", "memberships", "members", "staff", "users", "packages");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);
        cn02 = insertBranch("CN02", "Chi nhánh 2", "ACTIVE");
        cn03Inactive = insertBranch("CN03", "Chi nhánh 3", "INACTIVE");

        ownerId = insertUser("owner-f18@example.com", UserRole.SUPER_ADMIN);
        managerCn01Id = insertStaff("ql-cn01-f18@example.com", UserRole.BRANCH_MANAGER, cn01, "QL01");
        receptionistCn01Id = insertStaff("lt-cn01-f18@example.com", UserRole.RECEPTIONIST, cn01, "LT01");
        receptionistCn02Id = insertStaff("lt-cn02-f18@example.com", UserRole.RECEPTIONIST, cn02, "LT02");
    }

    @Test
    @DisplayName("TC-F18.6.1-01a: Chủ chuỗi tạo gói toàn chuỗi (branchId = null); lễ tân CN01 và CN02 đều thấy khi bán")
    void ownerCreatesChainPackageVisibleToAllBranches() throws Exception {
        String body = """
            {"code":"TC-TIME-30","name":"Toàn chuỗi 30 ngày","type":"TIME","durationDays":30,"sessionCount":null,"price":900000,"description":null,"branchId":null}
            """;
        mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("TC-TIME-30"))
            .andExpect(jsonPath("$.branchId").value(nullValue()))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(get("/api/v1/packages").with(bearer(receptionistCn01Id, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.code=='TC-TIME-30')].branchId", contains(nullValue())));

        mvc.perform(get("/api/v1/packages").with(bearer(receptionistCn02Id, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.code=='TC-TIME-30')].branchId", contains(nullValue())));
    }

    @Test
    @DisplayName("TC-F18.6.1-01b: Tạo gói toàn chuỗi ghi đúng một dòng nhật ký CREATE với branch_id rỗng (BR-F18-13)")
    void ownerCreatesChainPackageRecordsCreateAuditLog() throws Exception {
        String body = """
            {"code":"TC-AUDIT-30","name":"Toàn chuỗi audit","type":"TIME","durationDays":30,"sessionCount":null,"price":900000,"description":null,"branchId":null}
            """;
        var created = mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn();
        Long packageId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        Integer auditCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM audit_logs WHERE entity = 'packages' AND entity_id = ? AND action = 'CREATE' AND branch_id IS NULL AND user_id = ?",
            Integer.class, packageId, ownerId);
        assertThat(auditCount).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F18.6.1-02a: Chủ chuỗi tạo gói cho CN02 thành công, cho CN03 INACTIVE trả 422, id không có trả 404")
    void ownerCreatesBranchPackageValidatesActiveBranch() throws Exception {
        String cn02Body = """
            {"code":"CN02-TIME-30","name":"Gói CN02","type":"TIME","durationDays":30,"price":600000,"branchId":%d}
            """.formatted(cn02);
        mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(cn02Body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.branchId").value(cn02.intValue()));

        mvc.perform(get("/api/v1/packages").with(bearer(receptionistCn02Id, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.code=='CN02-TIME-30')]").isNotEmpty());

        mvc.perform(get("/api/v1/packages").with(bearer(receptionistCn01Id, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.code=='CN02-TIME-30')]").isEmpty());

        String inactiveBody = """
            {"code":"CN03-TIME-30","name":"Gói CN03","type":"TIME","durationDays":30,"price":600000,"branchId":%d}
            """.formatted(cn03Inactive);
        mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(inactiveBody))
            .andExpect(status().isUnprocessableContent());

        String missingBody = """
            {"code":"CN99-TIME-30","name":"Gói 99","type":"TIME","durationDays":30,"price":600000,"branchId":999999}
            """;
        mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(missingBody))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-F18.6.1-02b: Tạo gói cho CN02 giữ khóa FOR SHARE chặn ngừng CN02 đồng thời cho tới khi giao dịch tạo gói xong")
    void createForBranchHoldsShareLockBlockingConcurrentDeactivate() throws Exception {
        CountDownLatch lockAcquired = new CountDownLatch(1);
        CountDownLatch proceedCreate = new CountDownLatch(1);
        doAnswer(inv -> {
            lockAcquired.countDown();
            proceedCreate.await(15, TimeUnit.SECONDS);
            return false;
        }).when(packageRepository).existsByCode("CN02-LOCK-30");

        try (var pool = Executors.newFixedThreadPool(2)) {
            String createBody = """
                {"code":"CN02-LOCK-30","name":"Gói khóa CN02","type":"TIME","durationDays":30,"price":600000,"branchId":%d}
                """.formatted(cn02);
            Future<Integer> createFuture = pool.submit(() ->
                mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                    .andReturn().getResponse().getStatus());

            assertThat(lockAcquired.await(15, TimeUnit.SECONDS)).isTrue();

            Future<Integer> deactivateFuture = pool.submit(() ->
                mvc.perform(put("/api/v1/branches/{id}/deactivate", cn02).with(bearer(ownerId, UserRole.SUPER_ADMIN)))
                    .andReturn().getResponse().getStatus());

            // Ngừng chi nhánh phải chờ FOR SHARE từ giao dịch tạo gói
            Thread.sleep(250);
            assertThat(deactivateFuture.isDone()).isFalse();

            proceedCreate.countDown();
            assertThat(createFuture.get(5, TimeUnit.SECONDS)).isEqualTo(201);
            assertThat(deactivateFuture.get(5, TimeUnit.SECONDS)).isEqualTo(200);
        }
    }

    @Test
    @DisplayName("TC-F18.6.1-03a: Chủ chuỗi sửa giá, ngừng bán gói toàn chuỗi; gói và hóa đơn cũ giữ giá, nhật ký branch_id rỗng")
    void ownerUpdatesAndDeactivatesChainPackagePreservingSoldHistoryAndAudit() throws Exception {
        String createBody = """
            {"code":"TC-TIME-30","name":"Toàn chuỗi 30 ngày","type":"TIME","durationDays":30,"price":900000,"branchId":null}
            """;
        var created = mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(createBody))
            .andExpect(status().isCreated())
            .andReturn();
        Long packageId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        Long member1 = insertMember("HV000101", "0912000101", cn01);
        Long member2 = insertMember("HV000102", "0912000102", cn02);
        sellPackage(receptionistCn01Id, member1, packageId);
        sellPackage(receptionistCn02Id, member2, packageId);

        mvc.perform(put("/api/v1/packages/{id}", packageId).with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content("{\"price\":950000}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.price").value(950000));

        mvc.perform(put("/api/v1/packages/{id}/deactivate", packageId).with(bearer(ownerId, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        List<Integer> invoiceTotals = jdbc.queryForList(
            "SELECT total FROM invoices ORDER BY id", Integer.class);
        assertThat(invoiceTotals).containsExactly(900_000, 900_000);

        List<Integer> itemPrices = jdbc.queryForList(
            "SELECT unit_price FROM invoice_items ORDER BY id", Integer.class);
        assertThat(itemPrices).containsExactly(900_000, 900_000);

        Integer auditCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM audit_logs WHERE entity = 'packages' AND entity_id = ? AND action = 'UPDATE' AND branch_id IS NULL",
            Integer.class, packageId);
        assertThat(auditCount).isEqualTo(1);

        mvc.perform(get("/api/v1/packages").with(bearer(receptionistCn01Id, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.code=='TC-TIME-30')]").isEmpty());
    }

    @Test
    @DisplayName("TC-F18.6.1-04a: Quản lý thấy gói toàn chuỗi nhưng sửa và ngừng bán trả 403")
    void managerCanViewChainPackageButCannotModifyOrDeactivate() throws Exception {
        String createBody = """
            {"code":"TC-TIME-30","name":"Toàn chuỗi 30 ngày","type":"TIME","durationDays":30,"price":900000,"branchId":null}
            """;
        var created = mvc.perform(post("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(createBody))
            .andExpect(status().isCreated())
            .andReturn();
        Long packageId = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/v1/packages").with(bearer(managerCn01Id, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[?(@.code=='TC-TIME-30')].branchId", contains(nullValue())));

        mvc.perform(put("/api/v1/packages/{id}", packageId).with(bearer(managerCn01Id, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content("{\"price\":950000}"))
            .andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/packages/{id}/deactivate", packageId).with(bearer(managerCn01Id, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F18.6.1-05a: Lễ tân tạo gói trả 403, không có token trả 401; chủ chuỗi lọc GET /packages?branchId=2 trả gói CN02 và toàn chuỗi")
    void receptionistAndUnauthenticatedCreateRejectedAndOwnerFiltersByBranch() throws Exception {
        String body = """
            {"code":"TC-TIME-30","name":"Toàn chuỗi 30 ngày","type":"TIME","durationDays":30,"price":900000,"branchId":null}
            """;
        mvc.perform(post("/api/v1/packages").with(bearer(receptionistCn01Id, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());

        mvc.perform(post("/api/v1/packages")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());

        insertPackage("PKG-CN01", "Gói CN01", cn01);
        insertPackage("PKG-CN02", "Gói CN02", cn02);
        insertPackage("PKG-CHAIN", "Gói toàn chuỗi", null);

        mvc.perform(get("/api/v1/packages").with(bearer(ownerId, UserRole.SUPER_ADMIN))
                .param("branchId", cn02.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[*].code", containsInAnyOrder("PKG-CN02", "PKG-CHAIN")));
    }

    private Long insertBranch(String code, String name, String status) {
        return jdbc.queryForObject(
            """
            INSERT INTO branches(code, name, open_time, close_time, status)
            VALUES (?, ?, '06:00', '22:00', ?)
            ON CONFLICT (code) DO UPDATE SET name = EXCLUDED.name, status = EXCLUDED.status
            RETURNING id
            """,
            Long.class, code, name, status);
    }

    private Long insertUser(String email, UserRole role) {
        return jdbc.queryForObject(
            "INSERT INTO users(email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
            Long.class, email, role.name());
    }

    private Long insertStaff(String email, UserRole role, Long branchId, String code) {
        Long userId = insertUser(email, role);
        jdbc.update(
            "INSERT INTO staff(user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?)",
            userId, branchId, code, "Nhân viên " + code);
        return userId;
    }

    private Long insertMember(String code, String phone, Long branchId) {
        return jdbc.queryForObject(
            "INSERT INTO members(member_code, full_name, phone, home_branch_id, status) VALUES (?, 'Hội viên test', ?, ?, 'ACTIVE') RETURNING id",
            Long.class, code, phone, branchId);
    }

    private void insertPackage(String code, String name, Long branchId) {
        jdbc.update(
            "INSERT INTO packages(branch_id, code, name, type, duration_days, price, status) VALUES (?, ?, ?, 'TIME', 30, 500000, 'ACTIVE')",
            branchId, code, name);
    }

    private void sellPackage(Long receptionistUserId, Long memberId, Long packageId) throws Exception {
        String createInvoice = json.writeValueAsString(Map.of(
            "memberId", memberId,
            "items", List.of(Map.of("itemType", "PACKAGE", "packageId", packageId, "quantity", 1))));
        var invRes = mvc.perform(post("/api/v1/invoices").with(bearer(receptionistUserId, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content(createInvoice))
            .andExpect(status().isCreated())
            .andReturn();
        Long invoiceId = json.readTree(invRes.getResponse().getContentAsString()).get("invoiceId").asLong();
        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId).with(bearer(receptionistUserId, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("{\"method\":\"CASH\"}"))
            .andExpect(status().isOk());
    }

    private RequestPostProcessor bearer(Long userId, UserRole role) {
        String token = tokens.generateAccessToken(userId, "user-" + userId + "@example.com", role);
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }
}
