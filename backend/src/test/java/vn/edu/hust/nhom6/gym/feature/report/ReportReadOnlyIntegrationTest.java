package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/** Kiểm thử tích hợp xác nhận 4 API xem F16 hoàn toàn chỉ đọc và không ghi audit_logs (T034, BR-F16-10). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ReportReadOnlyIntegrationTest {
    private static final List<String> MONITORED_TABLES = List.of(
        "invoices",
        "invoice_items",
        "memberships",
        "pt_sessions",
        "class_sessions",
        "class_bookings",
        "audit_logs");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    ReportFixtures f;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 10, 0));
        f = new ReportFixtures(jdbc, tokens);
        f.reset();
    }

    @Test
    @DisplayName("TC-F16.1.2-06a: gọi lần lượt 4 API xem báo cáo không làm thay đổi số dòng bảng nghiệp vụ và audit_logs")
    void viewApisAreStrictlyReadOnly() throws Exception {
        Map<String, Long> before = snapshotCounts();

        for (String ep : List.of(
                "/api/v1/reports/packages",
                "/api/v1/reports/trainers",
                "/api/v1/reports/classes",
                "/api/v1/reports/retention")) {
            mvc.perform(get(ep).with(f.managerCn01())
                    .param("from", "2026-11-01")
                    .param("to", "2026-11-30"))
                .andExpect(status().isOk());
        }

        assertThat(snapshotCounts()).isEqualTo(before);
    }

    private Map<String, Long> snapshotCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String table : MONITORED_TABLES) {
            counts.put(table, f.sale.count(table));
        }
        return counts;
    }
}
