package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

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
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp {@code GET /api/v1/promotions} và {@code GET /api/v1/promotions/{id}}
 * (F14 T021, UC-F14.3, US-F14.3.1, AC-F14.3.1-01 đến -03).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PromotionListIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long cn01;
    Long cn02;
    Long managerCn01;
    Long owner;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 10, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("TRUNCATE TABLE audit_logs, payments, invoice_items, invoices, promotions RESTART IDENTITY CASCADE");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        cn01 = sale.cn01;
        cn02 = sale.cn02;
        managerCn01 = sale.staff("ql.pl@example.com", UserRole.BRANCH_MANAGER, cn01);
        owner = sale.staff("sa.pl@example.com", UserRole.SUPER_ADMIN, null);
    }

    private Long insertPromo(Long branchId, String code, String startAt, String endAt,
            Integer usageLimit, int usedCount, String status) {
        return jdbc.queryForObject("""
            INSERT INTO promotions (branch_id, code, type, value, start_at, end_at, usage_limit, used_count, status)
            VALUES (?, ?, 'FIXED', 50000, ?::timestamptz, ?::timestamptz, ?, ?, ?) RETURNING id""",
            Long.class, branchId, code, startAt, endAt, usageLimit, usedCount, status);
    }

    @Test
    @DisplayName("TC-F14.3.1-01a: quản lý CN01 thấy mã CN01 + mã toàn chuỗi (không thấy CN02); chủ chuỗi thấy tất cả và lọc theo branchId; lễ tân → 403")
    void listAndDetailScope() throws Exception {
        insertPromo(cn01, "CN1-A", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        insertPromo(cn01, "CN1-B", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Long cn2Promo = insertPromo(cn02, "CN2-A", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        Long chainPromo = insertPromo(null, "CHAIN-A", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");

        mvc.perform(get("/api/v1/promotions")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(3)))
            .andExpect(jsonPath("$.content[*].code", containsInAnyOrder("CN1-A", "CN1-B", "CHAIN-A")));

        mvc.perform(get("/api/v1/promotions").with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(4)));

        mvc.perform(get("/api/v1/promotions")
                .param("branchId", String.valueOf(cn02))
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("CN2-A"));

        mvc.perform(get("/api/v1/promotions/{id}", chainPromo)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("CHAIN-A"));

        mvc.perform(get("/api/v1/promotions/{id}", cn2Promo)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isNotFound());

        Long receptionist = sale.staff("lt.pl@example.com", UserRole.RECEPTIONIST, cn01);
        mvc.perform(get("/api/v1/promotions").with(sale.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F14.3.1-02b: lọc danh sách theo tình trạng hiển thị RUNNING chỉ trả mã đang chạy")
    void filterByDisplayStatusInDatabase() throws Exception {
        insertPromo(cn01, "P-SCHED", "2026-12-05T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        insertPromo(cn01, "P-RUN", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 10, 2, "ACTIVE");
        insertPromo(cn01, "P-EXP", "2026-11-01T00:00:00+07:00", "2026-12-01T23:59:00+07:00", null, 0, "ACTIVE");
        insertPromo(cn01, "P-USED", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 5, 5, "ACTIVE");
        insertPromo(cn01, "P-OFF", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "INACTIVE");

        mvc.perform(get("/api/v1/promotions")
                .param("status", "RUNNING")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("P-RUN"))
            .andExpect(jsonPath("$.content[0].displayStatus").value("RUNNING"))
            .andExpect(jsonPath("$.content[0].remainingUses").value(8));

        mvc.perform(get("/api/v1/promotions")
                .param("status", "INVALID")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-F14.3.1-03a: tìm theo một phần mã q=he không phân biệt hoa thường chỉ trả HE2026")
    void searchByPartialCodeCaseInsensitive() throws Exception {
        insertPromo(cn01, "HE2026", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");
        insertPromo(cn01, "TET2027", "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE");

        mvc.perform(get("/api/v1/promotions")
                .param("q", "he")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(1)))
            .andExpect(jsonPath("$.content[0].code").value("HE2026"));
    }
}
