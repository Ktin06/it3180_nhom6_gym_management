package vn.edu.hust.nhom6.gym.feature.report;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/** Kiểm thử tích hợp API báo cáo tỷ lệ giữ chân / gia hạn (T029, US-F16.4.1). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class RetentionReportIntegrationTest {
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

    private Long paidPackageItem(Long memberId, Long pkgId) {
        Long inv = f.invoice(f.cn01, memberId, "PAID", 500_000, 0, LocalDateTime.of(2026, 10, 15, 10, 0));
        return f.packageInvoiceItem(inv, pkgId, "Gói gia hạn", 1, 500_000, 0);
    }

    @Test
    @DisplayName("TC-F16.4.1-01a: tính đúng tỷ lệ gia hạn theo loại gói (3/4 = 75.0%)")
    void computesRetentionRateByPackageType() throws Exception {
        Long timePkg = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");
        for (int i = 1; i <= 4; i++) {
            Long m = f.member(f.cn01, "HV " + i);
            Long oldItem = paidPackageItem(m, timePkg);
            f.membership(m, timePkg, "TIME", f.cn01, f.cn01, oldItem,
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 10, 15), "EXPIRED");
            if (i <= 3) {
                Long newItem = paidPackageItem(m, timePkg);
                f.membership(m, timePkg, "TIME", f.cn01, f.cn01, newItem,
                    LocalDate.of(2026, 10, 20), LocalDate.of(2026, 11, 20), "ACTIVE");
            }
        }

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.renewalWindowDays").value(30))
            .andExpect(jsonPath("$.pendingWindow").value(false))
            .andExpect(jsonPath("$.rows", hasSize(3)))
            .andExpect(jsonPath("$.rows[0].packageType").value("TIME"))
            .andExpect(jsonPath("$.rows[0].expired").value(4))
            .andExpect(jsonPath("$.rows[0].renewed").value(3))
            .andExpect(jsonPath("$.rows[0].rate").value(75.0))
            .andExpect(jsonPath("$.total.expired").value(4))
            .andExpect(jsonPath("$.total.renewed").value(3))
            .andExpect(jsonPath("$.total.rate").value(75.0));
    }

    @Test
    @DisplayName("TC-F16.4.1-02a: biên 30 ngày (+30 ngày tính gia hạn, +31 ngày không tính)")
    void boundaryThirtyDays() throws Exception {
        Long timePkg = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");

        Long mx = f.member(f.cn01, "HV X");
        f.membership(mx, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(mx, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");
        // 10/10 + 30 ngày = 09/11 -> tính
        f.membership(mx, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(mx, timePkg),
            LocalDate.of(2026, 11, 9), LocalDate.of(2026, 12, 9), "ACTIVE");

        Long my = f.member(f.cn01, "HV Y");
        f.membership(my, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(my, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");
        // 10/10 + 31 ngày = 10/11 -> không tính
        f.membership(my, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(my, timePkg),
            LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 10), "ACTIVE");

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].expired").value(2))
            .andExpect(jsonPath("$.rows[0].renewed").value(1))
            .andExpect(jsonPath("$.rows[0].rate").value(50.0));
    }

    @Test
    @DisplayName("TC-F16.4.1-03a: gia hạn nối tiếp mua trước khi hết hạn (UPCOMING -> ACTIVE) tính là đã gia hạn")
    void upcomingRenewalCountsAsRenewed() throws Exception {
        Long sesPkg = f.pkg("SES10", "10 buổi", "SESSION", 10, 600_000, f.cn01, "ACTIVE");
        Long m = f.member(f.cn01, "HV Nối Tiếp");

        f.membership(m, sesPkg, "SESSION", f.cn01, f.cn01, paidPackageItem(m, sesPkg),
            LocalDate.of(2026, 9, 20), LocalDate.of(2026, 10, 20), "EXPIRED");
        f.membership(m, sesPkg, "SESSION", f.cn01, f.cn01, paidPackageItem(m, sesPkg),
            LocalDate.of(2026, 10, 21), LocalDate.of(2026, 11, 21), "UPCOMING");

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[1].packageType").value("SESSION"))
            .andExpect(jsonPath("$.rows[1].expired").value(1))
            .andExpect(jsonPath("$.rows[1].renewed").value(1))
            .andExpect(jsonPath("$.rows[1].rate").value(100.0));
    }

    @Test
    @DisplayName("TC-F16.4.1-04a: mua gói mới khác loại (TIME -> PT) không tính gia hạn cho TIME")
    void differentPackageTypeDoesNotCount() throws Exception {
        Long timePkg = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");
        Long ptPkg = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long m = f.member(f.cn01, "HV Đổi Loại");

        f.membership(m, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");
        f.membership(m, ptPkg, "PT", f.cn01, f.cn01, paidPackageItem(m, ptPkg),
            LocalDate.of(2026, 10, 12), LocalDate.of(2026, 11, 12), "ACTIVE");

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].expired").value(1))
            .andExpect(jsonPath("$.rows[0].renewed").value(0))
            .andExpect(jsonPath("$.rows[0].rate").value(0.0));
    }

    @Test
    @DisplayName("TC-F16.4.1-05a: gói mới PENDING, CANCELLED hoặc nhận chuyển nhượng (invoice_item_id rỗng) không tính gia hạn")
    void pendingCancelledAndTransferredInDoNotCountAsRenewal() throws Exception {
        Long timePkg = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");

        Long m1 = f.member(f.cn01, "HV Pending");
        f.membership(m1, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m1, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");
        f.membership(m1, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m1, timePkg),
            LocalDate.of(2026, 10, 15), LocalDate.of(2026, 11, 15), "PENDING");

        Long m2 = f.member(f.cn01, "HV Cancelled");
        f.membership(m2, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m2, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");
        f.membership(m2, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m2, timePkg),
            LocalDate.of(2026, 10, 15), LocalDate.of(2026, 11, 15), "CANCELLED");

        Long m3 = f.member(f.cn01, "HV Nhận Chuyển Nhượng");
        f.membership(m3, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m3, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");
        // Nhận chuyển nhượng: invoice_item_id = null
        f.membership(m3, timePkg, "TIME", f.cn01, f.cn01, null,
            LocalDate.of(2026, 10, 15), LocalDate.of(2026, 11, 15), "ACTIVE");

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].expired").value(3))
            .andExpect(jsonPath("$.rows[0].renewed").value(0));
    }

    @Test
    @DisplayName("TC-F16.4.1-06a: gói ở trạng thái TRANSFERRED hoặc CANCELLED không tính vào mẫu số")
    void transferredAndCancelledExcludedFromDenominator() throws Exception {
        Long timePkg = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");
        Long m1 = f.member(f.cn01, "HV 1");
        Long m2 = f.member(f.cn01, "HV 2");

        f.membership(m1, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m1, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "TRANSFERRED");
        f.membership(m2, timePkg, "TIME", f.cn01, f.cn01, paidPackageItem(m2, timePkg),
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "CANCELLED");

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].expired").value(0))
            .andExpect(jsonPath("$.total.expired").value(0));
    }

    @Test
    @DisplayName("TC-F16.4.1-07a: gói bán ở chi nhánh 2 (sold_branch_id=2) không tính cho chi nhánh 1")
    void excludesPackagesSoldAtOtherBranch() throws Exception {
        Long chainPkg = f.pkg("CHAIN1M", "Toàn chuỗi 1 tháng", "TIME", null, 700_000, null, "ACTIVE");
        Long m = f.member(f.cn01, "HV Tập CN1 Mua CN2");

        f.membership(m, chainPkg, "TIME", null, f.cn02, null,
            LocalDate.of(2026, 9, 10), LocalDate.of(2026, 10, 10), "EXPIRED");

        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total.expired").value(0));
    }

    @Test
    @DisplayName("TC-F16.4.1-08a: không có gói hết hạn vẫn trả đủ 3 dòng TIME/SESSION/PT với rate null")
    void emptyPeriodReturnsThreeZeroRowsWithNullRate() throws Exception {
        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(3)))
            .andExpect(jsonPath("$.rows[0].packageType").value("TIME"))
            .andExpect(jsonPath("$.rows[0].rate").value(nullValue()))
            .andExpect(jsonPath("$.rows[1].packageType").value("SESSION"))
            .andExpect(jsonPath("$.rows[1].rate").value(nullValue()))
            .andExpect(jsonPath("$.rows[2].packageType").value("PT"))
            .andExpect(jsonPath("$.rows[2].rate").value(nullValue()))
            .andExpect(jsonPath("$.total.expired").value(0))
            .andExpect(jsonPath("$.total.renewed").value(0))
            .andExpect(jsonPath("$.total.rate").value(nullValue()));
    }

    @Test
    @DisplayName("TC-F16.4.1-09a: pendingWindow = true khi to + 30 > hôm nay, false khi to + 30 <= hôm nay")
    void pendingWindowBoundary() throws Exception {
        // Hôm nay 02/12/2026:
        // to = 30/11/2026 -> to + 30 = 30/12 > 02/12 -> pendingWindow = true
        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pendingWindow").value(true));

        // to = 02/11/2026 -> to + 30 = 02/12 == 02/12 (không sau hôm nay) -> pendingWindow = false
        mvc.perform(get("/api/v1/reports/retention").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-02"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pendingWindow").value(false));
    }
}
