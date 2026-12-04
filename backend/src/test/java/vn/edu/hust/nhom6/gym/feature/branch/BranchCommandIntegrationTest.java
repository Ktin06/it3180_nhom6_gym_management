package vn.edu.hust.nhom6.gym.feature.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp {@code POST /api/v1/branches} và {@code PUT /api/v1/branches/{id}} (F18 T013, T015, UC-F18.2).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BranchCommandIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    SaleFixtures sale;
    Long owner;

    @BeforeEach
    void setUp() {
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE audit_logs RESTART IDENTITY CASCADE");
        jdbc.update("DELETE FROM branches WHERE code NOT IN ('CN01', 'CN02')");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        jdbc.update("""
            UPDATE branches
            SET name = 'Chi nhánh 2', address = NULL, phone = NULL,
                open_time = '06:00', close_time = '22:00', capacity = NULL, status = 'ACTIVE'
            WHERE code = 'CN02'""");
        owner = sale.staff("cc.bc@example.com", UserRole.SUPER_ADMIN, null);
    }

    @AfterEach
    void tearDown() {
        jdbc.execute("TRUNCATE TABLE audit_logs RESTART IDENTITY CASCADE");
        jdbc.update("DELETE FROM branches WHERE code NOT IN ('CN01', 'CN02')");
        jdbc.update("""
            UPDATE branches
            SET name = 'Chi nhánh 2', address = NULL, phone = NULL,
                open_time = '06:00', close_time = '22:00', capacity = NULL, status = 'ACTIVE'
            WHERE code = 'CN02'""");
    }

    @Test
    @DisplayName("TC-F18.2.1-01a: chủ chuỗi thêm chi nhánh hợp lệ → 201 ACTIVE, chuẩn hóa số điện thoại, ghi audit_logs CREATE với branch_id = id mới")
    void createBranchSuccessAndAuditLogged() throws Exception {
        String body = """
            {
              "code": "CN03",
              "name": "  Chi nhánh Cầu Giấy  ",
              "address": "12 Xuân Thủy, Cầu Giấy, Hà Nội",
              "phone": "+84 912 345 678",
              "openTime": "06:00",
              "closeTime": "22:00",
              "capacity": 150
            }
            """;

        mvc.perform(post("/api/v1/branches")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.code").value("CN03"))
            .andExpect(jsonPath("$.name").value("Chi nhánh Cầu Giấy"))
            .andExpect(jsonPath("$.phone").value("0912345678"))
            .andExpect(jsonPath("$.openTime").value("06:00"))
            .andExpect(jsonPath("$.closeTime").value("22:00"))
            .andExpect(jsonPath("$.capacity").value(150))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.isDefault").value(false));

        Long newId = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN03'", Long.class);
        Map<String, Object> audit = jdbc.queryForMap(
            "SELECT action, entity, entity_id, branch_id, old_value, new_value FROM audit_logs WHERE entity = 'branches'");
        assertThat(audit.get("action")).isEqualTo("CREATE");
        assertThat(((Number) audit.get("entity_id")).longValue()).isEqualTo(newId);
        assertThat(((Number) audit.get("branch_id")).longValue()).isEqualTo(newId);
        assertThat(audit.get("old_value")).isNull();
        assertThat(String.valueOf(audit.get("new_value"))).contains("CN03");
    }

    @Test
    @DisplayName("TC-F18.2.1-02a: thêm chi nhánh trùng mã kể cả chi nhánh INACTIVE → 409, không tạo dòng mới")
    void duplicateCodeIncludingInactiveReturns409() throws Exception {
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('CN03', 'Chi nhánh cũ', '06:00', '22:00', 'INACTIVE')""");

        String body = """
            {"code":"CN03","name":"Chi nhánh mới","openTime":"06:00","closeTime":"22:00"}
            """;
        mvc.perform(post("/api/v1/branches")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Mã chi nhánh 'CN03' đã tồn tại."));

        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM branches WHERE code = 'CN03'", Long.class);
        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("TC-F18.2.1-02b: hai yêu cầu thêm cùng mã đồng thời → đúng một 201, một 409 (NF6)")
    void concurrentCreateSameCodeYieldsOne201AndOne409() throws Exception {
        String body = """
            {"code":"CN88","name":"Chi nhánh đồng thời","openTime":"06:00","closeTime":"22:00","capacity":50}
            """;
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            var task = (java.util.concurrent.Callable<Integer>) () -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/branches")
                        .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                    .andReturn().getResponse().getStatus();
            };
            Future<Integer> f1 = pool.submit(task);
            Future<Integer> f2 = pool.submit(task);
            ready.await();
            start.countDown();
            List<Integer> statuses = List.of(f1.get(), f2.get());
            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        }
    }

    @Test
    @DisplayName("TC-F18.2.1-03a: kiểm tra biên giờ mở/đóng, sức chứa, định dạng mã → sai trả 400; biên đúng (sau 1 phút, sức chứa 1) trả 201")
    void validationBoundaries() throws Exception {
        // Giờ đóng = giờ mở
        mvc.perform(post("/api/v1/branches").with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"CN10","name":"CN 10","openTime":"08:00","closeTime":"08:00"}"""))
            .andExpect(status().isBadRequest());

        // Giờ đóng trước giờ mở
        mvc.perform(post("/api/v1/branches").with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"CN10","name":"CN 10","openTime":"22:00","closeTime":"06:00"}"""))
            .andExpect(status().isBadRequest());

        // Sức chứa = 0
        mvc.perform(post("/api/v1/branches").with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"CN10","name":"CN 10","openTime":"06:00","closeTime":"22:00","capacity":0}"""))
            .andExpect(status().isBadRequest());

        // Mã chữ thường có gạch ngang
        mvc.perform(post("/api/v1/branches").with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"cn-2","name":"CN 10","openTime":"06:00","closeTime":"22:00"}"""))
            .andExpect(status().isBadRequest());

        // Biên hợp lệ: đóng sau mở đúng 1 phút, sức chứa 1
        mvc.perform(post("/api/v1/branches").with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"CN10","name":"CN Biên","openTime":"06:00","closeTime":"06:01","capacity":1}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.openTime").value("06:00"))
            .andExpect(jsonPath("$.closeTime").value("06:01"))
            .andExpect(jsonPath("$.capacity").value(1));
    }

    @Test
    @DisplayName("TC-F18.2.1-04a: sửa chi nhánh gửi kèm code khác thì code giữ nguyên; nhật ký UPDATE chỉ ghi các trường thay đổi; không đổi không ghi thêm nhật ký")
    void updateIgnoresCodeAndAuditsOnlyChanges() throws Exception {
        String updateBody = """
            {
              "code": "CN09",
              "name": "Chi nhánh Cầu Giấy Mới",
              "address": "99 Cầu Giấy",
              "phone": "0988777666",
              "openTime": "06:00",
              "closeTime": "23:00",
              "capacity": 180
            }
            """;

        mvc.perform(put("/api/v1/branches/{id}", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("CN02"))
            .andExpect(jsonPath("$.name").value("Chi nhánh Cầu Giấy Mới"))
            .andExpect(jsonPath("$.closeTime").value("23:00"));

        Map<String, Object> audit = jdbc.queryForMap(
            "SELECT action, branch_id, old_value, new_value FROM audit_logs WHERE entity = 'branches'");
        assertThat(audit.get("action")).isEqualTo("UPDATE");
        assertThat(((Number) audit.get("branch_id")).longValue()).isEqualTo(sale.cn02);
        assertThat(String.valueOf(audit.get("old_value"))).contains("Chi nhánh 2").contains("22:00");
        assertThat(String.valueOf(audit.get("new_value"))).contains("Chi nhánh Cầu Giấy Mới").contains("23:00");

        // Gửi lại y nguyên không đổi gì -> không ghi thêm dòng audit_logs
        mvc.perform(put("/api/v1/branches/{id}", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateBody))
            .andExpect(status().isOk());

        Long auditCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE entity = 'branches'", Long.class);
        assertThat(auditCount).isEqualTo(1L);
    }

    @Test
    @DisplayName("TC-F18.2.1-06a: quản lý chi nhánh và lễ tân gọi POST/PUT chi nhánh → 403; không token → 401")
    void rejectsNonSuperAdminAndUnauthenticated() throws Exception {
        Long manager = sale.staff("ql.bc@example.com", UserRole.BRANCH_MANAGER, sale.cn01);
        Long receptionist = sale.staff("lt.bc@example.com", UserRole.RECEPTIONIST, sale.cn01);
        String body = """
            {"code":"CN99","name":"CN 99","openTime":"06:00","closeTime":"22:00"}
            """;

        mvc.perform(post("/api/v1/branches").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/branches").with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/branches").with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/branches/{id}", sale.cn02).with(sale.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
    }
}
