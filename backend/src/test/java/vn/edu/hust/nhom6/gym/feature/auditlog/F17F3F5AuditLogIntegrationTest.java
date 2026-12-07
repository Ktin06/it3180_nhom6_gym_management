package vn.edu.hust.nhom6.gym.feature.auditlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PackageInvoiceDto;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PayInvoiceRequest;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceSource;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.PaymentMethod;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.invoice.service.PortalInvoiceService;

/**
 * Kiểm thử tích hợp US-F17.1.2 (T036–T039): ghi nhật ký ở F3 (sửa/ngừng gói) và F5 (hủy hóa đơn, hoàn tiền).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class F17F3F5AuditLogIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired InvoiceService invoiceService;
    @Autowired PortalInvoiceService portalInvoiceService;
    @Autowired JsonMapper json;

    SaleFixtures f;
    Long manager;
    Long receptionist;
    Long member;
    Long pkgId;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 11, 20, 9, 0));
        f = new SaleFixtures(jdbc, tokens);
        f.reset();
        manager = f.staff("ql-f17@example.com", UserRole.BRANCH_MANAGER, f.cn01);
        receptionist = f.staff("lt-f17@example.com", UserRole.RECEPTIONIST, f.cn01);
        member = f.member("HV000999", "0912000999", f.cn01, "ACTIVE");
        pkgId = f.pkg("PKG_F17", "TIME", null, 1_500_000, f.cn01, "ACTIVE");
    }

    @Test
    @DisplayName("TC-F17.1.2-01a: đổi giá gói ghi UPDATE với trường đã đổi; gửi lại cùng body không ghi")
    void updatePackageRecordsChangedFieldsOnly() throws Exception {
        String body = """
            {"price": 1200000}
            """;

        mvc.perform(put("/api/v1/packages/{id}", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk());

        List<Map<String, Object>> logs = jdbc.queryForList(
            "SELECT action, entity, entity_id, branch_id, user_id, old_value::text AS old_val, new_value::text AS new_val "
                + "FROM audit_logs WHERE entity = 'packages' AND entity_id = ?", pkgId);
        assertThat(logs).hasSize(1);
        Map<String, Object> row = logs.get(0);
        assertThat(row.get("action")).isEqualTo("UPDATE");
        assertThat(((Number) row.get("branch_id")).longValue()).isEqualTo(f.cn01);
        assertThat(((Number) row.get("user_id")).longValue()).isEqualTo(manager);

        Map<String, Object> oldMap = json.readValue((String) row.get("old_val"), new TypeReference<>() {});
        Map<String, Object> newMap = json.readValue((String) row.get("new_val"), new TypeReference<>() {});
        assertThat(oldMap).containsExactlyEntriesOf(Map.of("price", 1_500_000));
        assertThat(newMap).containsExactlyEntriesOf(Map.of("price", 1_200_000));

        // Gửi lại cùng body không đổi trường nào -> không ghi thêm dòng
        mvc.perform(put("/api/v1/packages/{id}", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk());

        Integer count = jdbc.queryForObject(
            "SELECT COUNT(*) FROM audit_logs WHERE entity = 'packages' AND entity_id = ?",
            Integer.class, pkgId);
        assertThat(count).isEqualTo(1);

        // Sửa trường khác (name) mà không đổi giá -> vẫn ghi chỉ trường đã đổi
        String renameBody = """
            {"name": "Gói 3 tháng mới"}
            """;
        mvc.perform(put("/api/v1/packages/{id}", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content(renameBody))
            .andExpect(status().isOk());

        List<Map<String, Object>> afterRename = jdbc.queryForList(
            "SELECT old_value::text AS old_val, new_value::text AS new_val "
                + "FROM audit_logs WHERE entity = 'packages' AND entity_id = ? ORDER BY id DESC LIMIT 1", pkgId);
        Map<String, Object> renameOld = json.readValue((String) afterRename.get(0).get("old_val"), new TypeReference<>() {});
        Map<String, Object> renameNew = json.readValue((String) afterRename.get(0).get("new_val"), new TypeReference<>() {});
        assertThat(renameOld).containsOnlyKeys("name");
        assertThat(renameNew).containsExactlyEntriesOf(Map.of("name", "Gói 3 tháng mới"));
    }

    @Test
    @DisplayName("TC-F17.1.2-02a: ngừng bán gói ghi DEACTIVATE với old_value ACTIVE và new_value INACTIVE")
    void deactivatePackageRecordsAuditLog() throws Exception {
        mvc.perform(put("/api/v1/packages/{id}/deactivate", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk());

        List<Map<String, Object>> logs = jdbc.queryForList(
            "SELECT action, entity, entity_id, branch_id, user_id, old_value::text AS old_val, new_value::text AS new_val "
                + "FROM audit_logs WHERE entity = 'packages' AND entity_id = ?", pkgId);
        assertThat(logs).hasSize(1);
        Map<String, Object> row = logs.get(0);
        assertThat(row.get("action")).isEqualTo("DEACTIVATE");
        assertThat(((Number) row.get("branch_id")).longValue()).isEqualTo(f.cn01);
        assertThat(((Number) row.get("user_id")).longValue()).isEqualTo(manager);

        Map<String, Object> oldMap = json.readValue((String) row.get("old_val"), new TypeReference<>() {});
        Map<String, Object> newMap = json.readValue((String) row.get("new_val"), new TypeReference<>() {});
        assertThat(oldMap).containsExactlyEntriesOf(Map.of("status", "ACTIVE"));
        assertThat(newMap).containsExactlyEntriesOf(Map.of("status", "INACTIVE"));
    }

    @Test
    @DisplayName("TC-F17.1.2-03a: hủy hóa đơn chờ ghi CANCEL với status và total")
    void cancelInvoiceRecordsAuditLog() throws Exception {
        PackageInvoiceDto created = invoiceService.createPackageInvoice(
            receptionist, f.cn01, member, pkgId, InvoiceSource.COUNTER);

        mvc.perform(put("/api/v1/invoices/{id}/cancel", created.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk());

        List<Map<String, Object>> logs = jdbc.queryForList(
            "SELECT action, entity, entity_id, branch_id, user_id, old_value::text AS old_val, new_value::text AS new_val "
                + "FROM audit_logs WHERE entity = 'invoices' AND entity_id = ? AND action = 'CANCEL'",
            created.invoiceId());
        assertThat(logs).hasSize(1);
        Map<String, Object> row = logs.get(0);
        assertThat(((Number) row.get("user_id")).longValue()).isEqualTo(receptionist);
        assertThat(((Number) row.get("branch_id")).longValue()).isEqualTo(f.cn01);

        Map<String, Object> oldMap = json.readValue((String) row.get("old_val"), new TypeReference<>() {});
        Map<String, Object> newMap = json.readValue((String) row.get("new_val"), new TypeReference<>() {});
        assertThat(oldMap).containsEntry("status", "PENDING");
        assertThat(((Number) oldMap.get("total")).longValue()).isEqualTo(1_500_000L);
        assertThat(newMap).containsEntry("status", "CANCELLED");
    }

    @Test
    @DisplayName("TC-F17.1.2-04a: hoàn tiền qua AuditLogService giữ khóa JSON và lấy đúng IP từ X-Forwarded-For")
    void refundRecordsAuditLogWithForwardedIp() throws Exception {
        PackageInvoiceDto created = invoiceService.createPackageInvoice(
            receptionist, f.cn01, member, pkgId, InvoiceSource.COUNTER);
        invoiceService.pay(
            new CurrentUser(receptionist, UserRole.RECEPTIONIST),
            created.invoiceId(),
            new PayInvoiceRequest(PaymentMethod.CASH, null));

        String refundBody = """
            {"refundReason": "Lễ tân bán nhầm gói, hoàn tiền theo yêu cầu"}
            """;

        mvc.perform(post("/api/v1/invoices/{id}/refund", created.invoiceId())
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER))
                .header("X-Forwarded-For", "203.0.113.5")
                .contentType(MediaType.APPLICATION_JSON)
                .content(refundBody))
            .andExpect(status().isOk());

        List<Map<String, Object>> logs = jdbc.queryForList(
            "SELECT action, entity, entity_id, branch_id, user_id, ip, old_value::text AS old_val, new_value::text AS new_val "
                + "FROM audit_logs WHERE entity = 'invoices' AND entity_id = ? AND action = 'REFUND'",
            created.invoiceId());
        assertThat(logs).hasSize(1);
        Map<String, Object> row = logs.get(0);
        assertThat(row.get("ip")).isEqualTo("203.0.113.5");
        assertThat(((Number) row.get("branch_id")).longValue()).isEqualTo(f.cn01);
        assertThat(((Number) row.get("user_id")).longValue()).isEqualTo(manager);

        Map<String, Object> oldMap = json.readValue((String) row.get("old_val"), new TypeReference<>() {});
        Map<String, Object> newMap = json.readValue((String) row.get("new_val"), new TypeReference<>() {});
        assertThat(oldMap).containsEntry("status", "PAID");
        assertThat(((Number) oldMap.get("total")).longValue()).isEqualTo(1_500_000L);
        assertThat(newMap).containsEntry("status", "REFUNDED");
        assertThat(((Number) newMap.get("total")).longValue()).isEqualTo(1_500_000L);
        assertThat(newMap).containsEntry("refundReason", "Lễ tân bán nhầm gói, hoàn tiền theo yêu cầu");
        assertThat(newMap).containsKeys("refundedAt", "membershipIds", "paymentIds");
    }

    @Test
    @DisplayName("TC-F17.1.2-01b: thao tác thất bại (400/422) không phát sinh dòng audit_logs")
    void failedOperationsDoNotRecordAuditLogs() throws Exception {
        // 1. Update gói với giá âm -> 400
        mvc.perform(put("/api/v1/packages/{id}", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"price\": -100}"))
            .andExpect(status().isBadRequest());

        // Tạo hóa đơn trước khi ngừng bán gói
        PackageInvoiceDto created = invoiceService.createPackageInvoice(
            receptionist, f.cn01, member, pkgId, InvoiceSource.COUNTER);

        // 2. Deactivate gói đã INACTIVE -> 422
        mvc.perform(put("/api/v1/packages/{id}/deactivate", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isOk());
        int countAfterDeactivate = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);

        mvc.perform(put("/api/v1/packages/{id}/deactivate", pkgId)
                .with(f.bearer(manager, UserRole.BRANCH_MANAGER)))
            .andExpect(status().isUnprocessableEntity());

        // 3. Cancel hóa đơn đã CANCELLED -> 422
        mvc.perform(put("/api/v1/invoices/{id}/cancel", created.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isOk());
        int countAfterCancel = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);

        mvc.perform(put("/api/v1/invoices/{id}/cancel", created.invoiceId())
                .with(f.bearer(receptionist, UserRole.RECEPTIONIST)))
            .andExpect(status().isUnprocessableEntity());

        int finalCount = jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs", Integer.class);
        assertThat(countAfterDeactivate).isEqualTo(1);
        assertThat(finalCount).isEqualTo(countAfterCancel);
    }

    @Test
    @DisplayName("TC-F17.1.2-03b: PortalInvoiceService.cancelExpired không ghi dòng CANCEL vào audit_logs")
    void portalCancelExpiredDoesNotRecordAuditLog() {
        PackageInvoiceDto portalInvoice = invoiceService.createPackageInvoice(
            receptionist, f.cn01, member, pkgId, InvoiceSource.MEMBER_PORTAL);
        // Đẩy thời gian tạo lùi 30 ngày để quá hạn
        jdbc.update("UPDATE invoices SET created_at = NOW() - INTERVAL '30 days' WHERE id = ?", portalInvoice.invoiceId());

        portalInvoiceService.cancelExpired();

        Integer cancelLogs = jdbc.queryForObject(
            "SELECT COUNT(*) FROM audit_logs WHERE entity = 'invoices' AND entity_id = ? AND action = 'CANCEL'",
            Integer.class, portalInvoice.invoiceId());
        assertThat(cancelLogs).isZero();
    }
}
