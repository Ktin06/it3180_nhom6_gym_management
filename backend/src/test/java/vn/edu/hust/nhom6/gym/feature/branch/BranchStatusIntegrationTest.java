package vn.edu.hust.nhom6.gym.feature.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp ngừng và mở lại chi nhánh {@code PUT /api/v1/branches/{id}/deactivate|activate} (F18 T021, UC-F18.3).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BranchStatusIntegrationTest {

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
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        owner = sale.staff("cc.bs@example.com", UserRole.SUPER_ADMIN, null);
    }

    @AfterEach
    void tearDown() {
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
    }

    @Test
    @DisplayName("TC-F18.3.1-02a: ngừng chi nhánh dù còn gói và hóa đơn chờ → 200 INACTIVE; dữ liệu giữ nguyên; ghi audit_logs UPDATE")
    void deactivateKeepsExistingDataAndAudits() throws Exception {
        Long receptionistCn02 = sale.staff("lt.cn02.bs2@example.com", UserRole.RECEPTIONIST, sale.cn02);
        Long m = sale.member("HV818320", "0988180320", sale.cn02, "ACTIVE");
        Long pkg = sale.pkg("BS_L", "TIME", null, 500_000, sale.cn02, "ACTIVE");
        Long msId = sale.membership(m, pkg, "TIME", sale.cn02, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);
        Long invId = jdbc.queryForObject("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status)
            VALUES ('HDBS01', ?, ?, ?, 'COUNTER', 500000, 500000, 'PENDING') RETURNING id""",
            Long.class, sale.cn02, m, receptionistCn02);

        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        assertThat(jdbc.queryForObject("SELECT status FROM memberships WHERE id = ?", String.class, msId))
            .isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("SELECT status FROM invoices WHERE id = ?", String.class, invId))
            .isEqualTo("PENDING");
        Map<String, Object> audit = jdbc.queryForMap(
            "SELECT action, branch_id, old_value, new_value FROM audit_logs WHERE entity = 'branches'");
        assertThat(audit.get("action")).isEqualTo("UPDATE");
        assertThat(((Number) audit.get("branch_id")).longValue()).isEqualTo(sale.cn02);
        assertThat(String.valueOf(audit.get("old_value"))).contains("ACTIVE");
        assertThat(String.valueOf(audit.get("new_value"))).contains("INACTIVE");
    }

    @Test
    @DisplayName("TC-F18.3.1-03a: ngừng chi nhánh mặc định CN01 → 422, CN01 vẫn ACTIVE")
    void cannotDeactivateDefaultBranch() throws Exception {
        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn01)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail")
                .value("Không thể ngừng chi nhánh mặc định, vì hội viên tự đăng ký được gắn vào chi nhánh này."));

        assertThat(jdbc.queryForObject("SELECT status FROM branches WHERE id = ?", String.class, sale.cn01))
            .isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("TC-F18.3.1-04a, TC-F18.3.1-05a: ngừng CN02 → lễ tân CN02 bị 403 ở check-in, public/class-branches ẩn CN02, CC vẫn lọc hóa đơn CN02; mở lại → lễ tân dùng lại được")
    void deactivateConsequencesAndReactivate() throws Exception {
        Long receptionistCn02 = sale.staff("lt.cn02.bs4@example.com", UserRole.RECEPTIONIST, sale.cn02);
        Long m = sale.member("HV818340", "0988180340", sale.cn02, "ACTIVE");
        jdbc.update("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status)
            VALUES ('HDBS04', ?, ?, ?, 'COUNTER', 500000, 500000, 'PENDING')""", sale.cn02, m, receptionistCn02);

        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk());

        // Lễ tân CN02 gọi tìm hội viên check-in -> 403
        mvc.perform(get("/api/v1/checkins/search-member").param("keyword", "HV818340")
                .with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());

        // Lớp công khai ẩn CN02 (BranchOption trả id, name)
        mvc.perform(get("/api/v1/public/class-branches"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].id", hasItem(sale.cn01.intValue())))
            .andExpect(jsonPath("$[*].id", not(hasItem(sale.cn02.intValue()))));

        // Chủ chuỗi vẫn lọc được hóa đơn CN02
        mvc.perform(get("/api/v1/invoices").param("branchId", String.valueOf(sale.cn02))
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].code").value("HDBS04"));

        // Mở lại CN02 -> lễ tân CN02 dùng lại được API
        mvc.perform(put("/api/v1/branches/{id}/activate", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        mvc.perform(get("/api/v1/checkins/search-member").param("keyword", "HV818340")
                .with(sale.bearer(receptionistCn02, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F18.3.1-06a: ngừng chi nhánh đã INACTIVE hoặc mở lại chi nhánh đang ACTIVE → 422")
    void invalidStatusTransitionsReturn422() throws Exception {
        mvc.perform(put("/api/v1/branches/{id}/activate", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chi nhánh đang hoạt động."));

        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk());

        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chi nhánh đã ngừng hoạt động."));
    }

    @Test
    @DisplayName("TC-F18.3.1-06b: hai yêu cầu ngừng cùng chi nhánh đồng thời → đúng một 200, một 422 (NF6)")
    void concurrentDeactivateYieldsOne200AndOne422() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            var task = (java.util.concurrent.Callable<Integer>) () -> {
                ready.countDown();
                start.await();
                return mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)
                        .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
                    .andReturn().getResponse().getStatus();
            };
            Future<Integer> f1 = pool.submit(task);
            Future<Integer> f2 = pool.submit(task);
            ready.await();
            start.countDown();
            assertThat(List.of(f1.get(), f2.get())).containsExactlyInAnyOrder(200, 422);
        }
    }

    @Test
    @DisplayName("TC-F18.3.1-07a: quản lý của chính CN02 gọi open-items/deactivate/activate → 403; không token → 401")
    void rejectsNonSuperAdminAndUnauthenticated() throws Exception {
        Long managerCn02 = sale.staff("ql.cn02.bs7@example.com", UserRole.BRANCH_MANAGER, sale.cn02);

        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/branches/{id}/deactivate", sale.cn02)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/branches/{id}/activate", sale.cn02)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/branches/{id}/open-items", sale.cn02)
                .with(sale.bearer(managerCn02, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isForbidden());
    }
}
