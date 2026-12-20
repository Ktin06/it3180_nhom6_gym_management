package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp sửa, ngừng, mở lại mã giảm giá (F14 T015, UC-F14.2, US-F14.2.1, AC-F14.2.1-01 đến -08).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PromotionUpdateIntegrationTest {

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
        managerCn01 = sale.staff("ql.pu@example.com", UserRole.BRANCH_MANAGER, cn01);
        owner = sale.staff("sa.pu@example.com", UserRole.SUPER_ADMIN, null);
    }

    private Long insertPromo(Long branchId, String code, String type, int value, Integer maxDiscount,
            Integer minAmount, String startAt, String endAt, Integer usageLimit, int usedCount,
            String status, int version) {
        return jdbc.queryForObject("""
            INSERT INTO promotions (branch_id, code, type, value, max_discount, min_amount,
                                    start_at, end_at, usage_limit, used_count, status, version)
            VALUES (?, ?, ?, ?, ?, ?, ?::timestamptz, ?::timestamptz, ?, ?, ?, ?) RETURNING id""",
            Long.class, branchId, code, type, value, maxDiscount, minAmount,
            startAt, endAt, usageLimit, usedCount, status, version);
    }

    @Test
    @DisplayName("TC-F14.2.1-01a: gia hạn và đổi số lượt mã đang có used_count = 40 → 200, giữ nguyên code và usedCount")
    void extendEndDateAndIncreaseUsageLimit() throws Exception {
        Long id = insertPromo(cn01, "HE2026", "PERCENT", 10, 150_000, 500_000,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 100, 40, "ACTIVE", 3);

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "type": "PERCENT",
                      "value": 10,
                      "maxDiscount": 150000,
                      "minAmount": 500000,
                      "startAt": "2026-12-01T00:00:00+07:00",
                      "endAt": "2027-01-15T23:59:00+07:00",
                      "usageLimit": 150,
                      "version": 3
                    }"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value("HE2026"))
            .andExpect(jsonPath("$.usageLimit").value(150))
            .andExpect(jsonPath("$.usedCount").value(40))
            .andExpect(jsonPath("$.remainingUses").value(110));
    }

    @Test
    @DisplayName("TC-F14.2.1-02a: sửa usageLimit < usedCount (39 < 40) → 422; bằng usedCount (40) → 200")
    void usageLimitCannotBeLessThanUsedCount() throws Exception {
        Long id = insertPromo(cn01, "LIM40", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 100, 40, "ACTIVE", 0);

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"FIXED","value":50000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","usageLimit":39,"version":0}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Số lượt tối đa không được nhỏ hơn số lượt đã dùng (40)."));

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"FIXED","value":50000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","usageLimit":40,"version":0}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.displayStatus").value("USED_UP"));
    }

    @Test
    @DisplayName("TC-F14.2.1-03a: khóa type/value/maxDiscount/minAmount khi used_count > 0 → 422; mã used_count = 0 vẫn sửa được")
    void discountLockedWhenUsedCountPositive() throws Exception {
        Long usedId = insertPromo(cn01, "USED1", "PERCENT", 10, 100_000, 500_000,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 100, 40, "ACTIVE", 0);
        Long unusedId = insertPromo(cn01, "UNUSED", "PERCENT", 10, 100_000, 500_000,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", 100, 0, "ACTIVE", 0);

        mvc.perform(put("/api/v1/promotions/{id}", usedId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"PERCENT","value":20,"maxDiscount":100000,"minAmount":500000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","usageLimit":100,"version":0}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi đã được dùng, không đổi được mức giảm. Hãy tạo mã mới."));

        mvc.perform(put("/api/v1/promotions/{id}", unusedId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"PERCENT","value":20,"maxDiscount":100000,"minAmount":500000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","usageLimit":100,"version":0}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.value").value(20));
    }

    @Test
    @DisplayName("TC-F14.2.1-04a: ngừng mã ACTIVE → 200 INACTIVE (ngừng lại → 422); mở lại → 200 ACTIVE (mở lại nữa → 422)")
    void deactivateAndActivateTransitions() throws Exception {
        Long id = insertPromo(cn01, "TOGGLE", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE", 0);

        mvc.perform(put("/api/v1/promotions/{id}/activate", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi đã ở trạng thái này."));

        mvc.perform(put("/api/v1/promotions/{id}/deactivate", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"))
            .andExpect(jsonPath("$.displayStatus").value("INACTIVE"));

        mvc.perform(put("/api/v1/promotions/{id}/deactivate", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isUnprocessableContent());

        mvc.perform(put("/api/v1/promotions/{id}/activate", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("TC-F14.2.1-05a: quản lý sửa mã chi nhánh khác → 404, sửa mã toàn chuỗi → 403; chủ chuỗi sửa cả hai → 200")
    void editScopeForManagerAndOwner() throws Exception {
        Long otherBranchId = insertPromo(cn02, "CN2X", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE", 0);
        Long chainId = insertPromo(null, "CHAINY", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE", 0);
        String body = """
            {"type":"FIXED","value":60000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","version":0}""";

        mvc.perform(put("/api/v1/promotions/{id}", otherBranchId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isNotFound());

        mvc.perform(put("/api/v1/promotions/{id}", chainId)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.detail").value("Chỉ chủ chuỗi được sửa mã khuyến mãi toàn chuỗi."));

        mvc.perform(put("/api/v1/promotions/{id}", otherBranchId)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());
        mvc.perform(put("/api/v1/promotions/{id}", chainId)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F14.2.1-06a: khóa lạc quan version cũ khi sửa mã → 409")
    void staleVersionReturns409() throws Exception {
        Long id = insertPromo(cn01, "VER3", "FIXED", 50_000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE", 3);
        String body = """
            {"type":"FIXED","value":60000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","version":3}""";

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.version").value(4));

        // Gửi lại với version cũ = 3 -> 409
        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi vừa được cập nhật bởi thao tác khác. Vui lòng tải lại."));
    }

    @Test
    @DisplayName("TC-F14.2.1-07a: sửa mã ghi audit UPDATE chỉ trường đổi; ngừng mã ghi DEACTIVATE")
    void updateAndDeactivateWriteAuditLogs() throws Exception {
        Long id = insertPromo(cn01, "AUD2", "PERCENT", 10, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE", 0);

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"PERCENT","value":20,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","version":0}"""))
            .andExpect(status().isOk());

        mvc.perform(put("/api/v1/promotions/{id}/deactivate", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk());

        List<Map<String, Object>> logs = jdbc.queryForList(
            "SELECT action, old_value, new_value FROM audit_logs WHERE entity = 'promotions' ORDER BY id ASC");
        assertThat(logs).hasSize(2);
        assertThat(logs.get(0).get("action")).isEqualTo("UPDATE");
        assertThat(String.valueOf(logs.get(0).get("old_value"))).contains("\"value\"").contains("10");
        assertThat(String.valueOf(logs.get(0).get("new_value"))).contains("\"value\"").contains("20");
        assertThat(logs.get(1).get("action")).isEqualTo("DEACTIVATE");
    }

    @Test
    @DisplayName("TC-F14.2.1-07b: chỉ sửa mức giảm thì nhật ký kèm type; sửa trường khác thì không kèm")
    void valueChangeAuditCarriesType() throws Exception {
        Long id = insertPromo(cn01, "AUD3", "FIXED", 50000, null, null,
            "2026-12-01T00:00:00+07:00", "2026-12-31T23:59:00+07:00", null, 0, "ACTIVE", 0);
        for (String body : List.of(
                """
                {"type":"FIXED","value":70000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","version":0}""",
                """
                {"type":"FIXED","value":70000,"usageLimit":5,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","version":1}""")) {
            mvc.perform(put("/api/v1/promotions/{id}", id)
                    .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        }

        List<Map<String, Object>> logs = jdbc.queryForList("""
            SELECT old_value = '{"type":"FIXED","value":50000}'::jsonb AS old_ok,
                new_value = '{"type":"FIXED","value":70000}'::jsonb AS new_ok,
                new_value = '{"usageLimit":5}'::jsonb AS limit_only
            FROM audit_logs WHERE entity = 'promotions' ORDER BY id""");
        assertThat(logs).hasSize(2);
        assertThat(logs.get(0)).containsEntry("old_ok", true).containsEntry("new_ok", true);
        assertThat(logs.get(1)).containsEntry("limit_only", true);
    }

    @Test
    @DisplayName("TC-F14.2.1-08a: sửa usageLimit của mã đã hết hạn khi giữ nguyên endAt → 200; đổi endAt về quá khứ → 422")
    void editExpiredPromotionKeepsOldEndAtOrRejectsNewPastEndAt() throws Exception {
        Long id = insertPromo(cn01, "EXP1", "FIXED", 50_000, null, null,
            "2026-11-01T00:00:00+07:00", "2026-12-01T23:59:00+07:00", 10, 5, "ACTIVE", 0);

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"FIXED","value":50000,"startAt":"2026-11-01T00:00:00+07:00","endAt":"2026-12-01T23:59:00+07:00","usageLimit":20,"version":0}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.usageLimit").value(20));

        mvc.perform(put("/api/v1/promotions/{id}", id)
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"type":"FIXED","value":50000,"startAt":"2026-11-01T00:00:00+07:00","endAt":"2026-11-30T23:59:00+07:00","usageLimit":20,"version":1}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Thời điểm kết thúc phải sau thời điểm hiện tại."));
    }
}
