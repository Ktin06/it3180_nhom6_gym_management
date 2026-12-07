package vn.edu.hust.nhom6.gym.feature.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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
 * Kiểm thử tích hợp {@code POST /api/v1/promotions} (F14 T010, UC-F14.1, US-F14.1.1, AC-F14.1.1-01 đến -10).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PromotionCreateIntegrationTest {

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
        managerCn01 = sale.staff("ql.pc@example.com", UserRole.BRANCH_MANAGER, cn01);
        owner = sale.staff("sa.pc@example.com", UserRole.SUPER_ADMIN, null);
    }

    @Test
    @DisplayName("TC-F14.1.1-01a: quản lý tạo mã PERCENT hợp lệ → 201, chuẩn hóa in hoa HE2026, branchId = 1, status = ACTIVE, usedCount = 0")
    void createPercentPromotion() throws Exception {
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "he2026",
                      "type": "PERCENT",
                      "value": 10,
                      "maxDiscount": 150000,
                      "minAmount": 500000,
                      "startAt": "2026-12-01T00:00:00+07:00",
                      "endAt": "2026-12-31T23:59:00+07:00",
                      "usageLimit": 100
                    }"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("HE2026"))
            .andExpect(jsonPath("$.branchId").value(cn01))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.displayStatus").value("RUNNING"))
            .andExpect(jsonPath("$.usedCount").value(0))
            .andExpect(jsonPath("$.remainingUses").value(100))
            .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    @DisplayName("TC-F14.1.1-02a: tạo mã FIXED không giới hạn lượt → 201, usageLimit và maxDiscount rỗng")
    void createFixedUnlimitedPromotion() throws Exception {
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": "GIAM50K",
                      "type": "FIXED",
                      "value": 50000,
                      "startAt": "2026-12-01T00:00:00+07:00",
                      "endAt": "2026-12-31T23:59:00+07:00"
                    }"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.usageLimit").doesNotExist())
            .andExpect(jsonPath("$.remainingUses").doesNotExist())
            .andExpect(jsonPath("$.maxDiscount").doesNotExist());
    }

    @Test
    @DisplayName("TC-F14.1.1-03a: mã trùng kể cả khác hoa thường, khoảng trắng, hoặc mã đã INACTIVE → 409")
    void duplicateCodeCaseInsensitiveRejected() throws Exception {
        jdbc.update("""
            INSERT INTO promotions (branch_id, code, type, value, start_at, end_at, status)
            VALUES (?, 'HE2026', 'PERCENT', 10, '2026-12-01T00:00:00+07:00', '2026-12-31T23:59:00+07:00', 'INACTIVE')""",
            cn01);

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "code": " He2026 ",
                      "type": "PERCENT",
                      "value": 10,
                      "startAt": "2026-12-01T00:00:00+07:00",
                      "endAt": "2026-12-31T23:59:00+07:00"
                    }"""))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("Mã khuyến mãi đã tồn tại."));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM promotions WHERE code = 'HE2026'", Long.class))
            .isEqualTo(1L);
    }

    @Test
    @DisplayName("TC-F14.1.1-04a: biên phần trăm 0 và 101 → 422; 1 và 100 → 201")
    void percentValueBoundaries() throws Exception {
        for (int bad : new int[]{0, 101}) {
            mvc.perform(post("/api/v1/promotions")
                    .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"code":"PCT-%d","type":"PERCENT","value":%d,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""
                        .formatted(bad, bad)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Mức giảm theo phần trăm phải từ 1 đến 100."));
        }
        for (int ok : new int[]{1, 100}) {
            mvc.perform(post("/api/v1/promotions")
                    .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"code":"PCT-%d","type":"PERCENT","value":%d,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""
                        .formatted(ok, ok)))
                .andExpect(status().isCreated());
        }
    }

    @Test
    @DisplayName("TC-F14.1.1-05a: biên FIXED 999 → 422, 1.000 → 201; FIXED kèm maxDiscount → 422")
    void fixedValueAndMaxDiscountBoundaries() throws Exception {
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"FIX999","type":"FIXED","value":999,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Số tiền giảm phải từ 1.000 đ."));

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"FIX1K","type":"FIXED","value":1000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""))
            .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"FIXMAX","type":"FIXED","value":50000,"maxDiscount":100000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chỉ mã giảm theo phần trăm mới có mức giảm tối đa."));
    }

    @Test
    @DisplayName("TC-F14.1.1-06a: endAt = startAt, endAt < startAt, hoặc endAt <= now → 422")
    void invalidTimeRangeRejected() throws Exception {
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"TM01","type":"FIXED","value":10000,"startAt":"2026-12-10T00:00:00+07:00","endAt":"2026-12-10T00:00:00+07:00"}"""))
            .andExpect(status().isUnprocessableContent());

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"TM02","type":"FIXED","value":10000,"startAt":"2026-12-10T00:00:00+07:00","endAt":"2026-12-09T00:00:00+07:00"}"""))
            .andExpect(status().isUnprocessableContent());

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"TM03","type":"FIXED","value":10000,"startAt":"2026-11-01T00:00:00+07:00","endAt":"2026-12-01T23:59:00+07:00"}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Thời điểm kết thúc phải sau thời điểm hiện tại."));
    }

    @Test
    @DisplayName("TC-F14.1.1-07a: mã sai định dạng (2 ký tự, có dấu cách giữa, dấu tiếng Việt, 51 ký tự) → 400")
    void invalidCodeFormatReturns400() throws Exception {
        for (String badCode : new String[]{"AB", "HE 2026", "GIẢM", "A".repeat(51)}) {
            mvc.perform(post("/api/v1/promotions")
                    .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"code":"%s","type":"FIXED","value":10000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""
                        .formatted(badCode)))
                .andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("TC-F14.1.1-08a: quản lý gửi branchId=2 hoặc rỗng vẫn gắn branchId=1; chủ chuỗi để rỗng tạo mã toàn chuỗi; chủ chuỗi chọn chi nhánh không tồn tại → 422")
    void branchScopeOnCreate() throws Exception {
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"QL-B1","type":"FIXED","value":10000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","branchId":%d}"""
                    .formatted(cn02)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.branchId").value(cn01));

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"CHAIN1","type":"FIXED","value":20000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.branchId").doesNotExist());

        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"BADBR","type":"FIXED","value":20000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","branchId":999999}"""))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chi nhánh không tồn tại trên hệ thống."));

        // Chi nhánh INACTIVE cũng bị từ chối 422 khi chủ chuỗi tạo mã
        jdbc.update("UPDATE branches SET status = 'INACTIVE' WHERE id = ?", cn02);
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"INACTBR","type":"FIXED","value":20000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","branchId":%d}"""
                    .formatted(cn02)))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Chi nhánh không tồn tại trên hệ thống."));
    }

    @Test
    @DisplayName("TC-F14.1.1-09a: lễ tân, huấn luyện viên, hội viên tạo mã → 403; không token → 401")
    void createAuthorization() throws Exception {
        Long receptionist = sale.staff("lt.pc@example.com", UserRole.RECEPTIONIST, cn01);
        Long trainer = sale.staff("hlv.pc@example.com", UserRole.TRAINER, cn01);
        Long member = sale.staff("hv.pc@example.com", UserRole.MEMBER, null);
        String body = """
            {"code":"NOAUTH","type":"FIXED","value":10000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00"}""";

        mvc.perform(post("/api/v1/promotions").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/promotions").with(sale.bearer(receptionist, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/promotions").with(sale.bearer(trainer, UserRole.TRAINER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/promotions").with(sale.bearer(member, UserRole.MEMBER))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F14.1.1-10a: tạo mã thành công ghi nhật ký audit_logs action=CREATE, entity=promotions")
    void createWritesAuditLog() throws Exception {
        mvc.perform(post("/api/v1/promotions")
                .with(sale.bearer(managerCn01, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"code":"AUDIT1","type":"PERCENT","value":15,"maxDiscount":100000,"startAt":"2026-12-01T00:00:00+07:00","endAt":"2026-12-31T23:59:00+07:00","usageLimit":50}"""))
            .andExpect(status().isCreated());

        Map<String, Object> audit = jdbc.queryForMap(
            "SELECT action, entity, branch_id, new_value FROM audit_logs WHERE entity = 'promotions'");
        assertThat(audit.get("action")).isEqualTo("CREATE");
        assertThat(((Number) audit.get("branch_id")).longValue()).isEqualTo(cn01);
        assertThat(String.valueOf(audit.get("new_value"))).contains("AUDIT1").contains("PERCENT").contains("15");
    }
}
