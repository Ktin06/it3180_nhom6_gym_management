package vn.edu.hust.nhom6.gym.feature.report;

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
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/** Kiểm thử tích hợp API báo cáo doanh thu theo gói (T010, US-F16.1.1). */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PackageReportIntegrationTest {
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
    @DisplayName("TC-F16.1.1-01a: gộp theo gói, trừ giảm giá và sắp xếp doanh thu giảm dần")
    void aggregatesPackagesSubtractedDiscountSortedDesc() throws Exception {
        Long member = f.member(f.cn01, "Nguyễn Văn A");
        Long gym1m = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");
        Long pt10 = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");

        Long invA = f.invoice(f.cn01, member, "PAID", 500_000, 0, LocalDateTime.of(2026, 11, 5, 10, 0));
        f.packageInvoiceItem(invA, gym1m, "Gym 1 tháng", 1, 500_000, 0);

        Long invB = f.invoice(f.cn01, member, "PAID", 500_000, 50_000, LocalDateTime.of(2026, 11, 10, 14, 0));
        f.packageInvoiceItem(invB, gym1m, "Gym 1 tháng (KM)", 1, 500_000, 50_000);

        Long invC = f.invoice(f.cn01, member, "PAID", 3_000_000, 0, LocalDateTime.of(2026, 11, 15, 9, 0));
        f.packageInvoiceItem(invC, pt10, "PT 10 buổi", 1, 3_000_000, 0);

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(2)))
            .andExpect(jsonPath("$.rows[0].packageCode").value("PT10"))
            .andExpect(jsonPath("$.rows[0].packageName").value("PT 10 buổi"))
            .andExpect(jsonPath("$.rows[0].quantity").value(1))
            .andExpect(jsonPath("$.rows[0].grossAmount").value(3_000_000))
            .andExpect(jsonPath("$.rows[0].discountAmount").value(0))
            .andExpect(jsonPath("$.rows[0].revenue").value(3_000_000))
            .andExpect(jsonPath("$.rows[1].packageCode").value("GYM1M"))
            .andExpect(jsonPath("$.rows[1].quantity").value(2))
            .andExpect(jsonPath("$.rows[1].grossAmount").value(1_000_000))
            .andExpect(jsonPath("$.rows[1].discountAmount").value(50_000))
            .andExpect(jsonPath("$.rows[1].revenue").value(950_000))
            .andExpect(jsonPath("$.totals.packageRevenue").value(3_950_000))
            .andExpect(jsonPath("$.totals.productRevenue").value(0))
            .andExpect(jsonPath("$.totals.transferFeeRevenue").value(0))
            .andExpect(jsonPath("$.totals.total").value(3_950_000));
    }

    @Test
    @DisplayName("TC-F16.1.1-02a: chỉ tính hóa đơn PAID, bỏ PENDING, CANCELLED, REFUNDED")
    void ignoresNonPaidInvoices() throws Exception {
        Long member = f.member(f.cn01, "Trần Thị B");
        Long gym1m = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");

        Long paid1 = f.invoice(f.cn01, member, "PAID", 500_000, 0, LocalDateTime.of(2026, 11, 2, 8, 0));
        f.packageInvoiceItem(paid1, gym1m, "Gym 1 tháng", 1, 500_000, 0);
        Long paid2 = f.invoice(f.cn01, member, "PAID", 500_000, 50_000, LocalDateTime.of(2026, 11, 3, 8, 0));
        f.packageInvoiceItem(paid2, gym1m, "Gym 1 tháng", 1, 500_000, 50_000);

        Long pending = f.invoice(f.cn01, member, "PENDING", 500_000, 0, null);
        f.packageInvoiceItem(pending, gym1m, "Gym 1 tháng", 1, 500_000, 0);
        Long cancelled = f.invoice(f.cn01, member, "CANCELLED", 500_000, 0, null);
        f.packageInvoiceItem(cancelled, gym1m, "Gym 1 tháng", 1, 500_000, 0);
        Long refunded = f.invoice(f.cn01, member, "REFUNDED", 500_000, 0, LocalDateTime.of(2026, 11, 4, 8, 0));
        f.packageInvoiceItem(refunded, gym1m, "Gym 1 tháng", 1, 500_000, 0);

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(1)))
            .andExpect(jsonPath("$.rows[0].quantity").value(2))
            .andExpect(jsonPath("$.rows[0].revenue").value(950_000));
    }

    @Test
    @DisplayName("TC-F16.1.1-03a: tính theo ngày thanh toán paid_at ở múi giờ Việt Nam quanh mốc nửa đêm")
    void respectsVietnamMidnightBoundary() throws Exception {
        Long member = f.member(f.cn01, "Lê Văn C");
        Long gym1m = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");

        // 00:30 01/11 VN = 17:30 31/10 UTC -> phải thuộc tháng 11, không thuộc tháng 10
        Long invD = f.invoice(f.cn01, member, "PAID", 500_000, 0, LocalDateTime.of(2026, 11, 1, 0, 30));
        f.packageInvoiceItem(invD, gym1m, "Gym 1 tháng", 1, 500_000, 0);

        // 23:50 30/11 VN = 16:50 30/11 UTC -> thuộc tháng 11
        Long invE = f.invoice(f.cn01, member, "PAID", 500_000, 0, LocalDateTime.of(2026, 11, 30, 23, 50));
        f.packageInvoiceItem(invE, gym1m, "Gym 1 tháng", 1, 500_000, 0);

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows[0].quantity").value(2))
            .andExpect(jsonPath("$.totals.total").value(1_000_000));

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-10-01")
                .param("to", "2026-10-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(0)))
            .andExpect(jsonPath("$.totals.total").value(0));
    }

    @Test
    @DisplayName("TC-F16.1.1-04a: đủ ba dòng tổng theo loại, gồm hóa đơn bán hàng khách lẻ (member_id rỗng) và phí chuyển nhượng")
    void includesWalkInProductAndTransferFeeTotals() throws Exception {
        Long member = f.member(f.cn01, "Phạm Thị D");
        Long gym1m = f.pkg("GYM1M", "Gym 1 tháng", "TIME", null, 500_000, f.cn01, "ACTIVE");
        Long pt10 = f.pkg("PT10", "PT 10 buổi", "PT", 10, 3_000_000, f.cn01, "ACTIVE");
        Long water = f.product("NUOC01", "Nước suối", 30_000);

        Long inv1 = f.invoice(f.cn01, member, "PAID", 1_000_000, 50_000, LocalDateTime.of(2026, 11, 5, 10, 0));
        f.packageInvoiceItem(inv1, gym1m, "Gym 1 tháng", 2, 500_000, 50_000);

        Long inv2 = f.invoice(f.cn01, member, "PAID", 3_000_000, 0, LocalDateTime.of(2026, 11, 6, 10, 0));
        f.packageInvoiceItem(inv2, pt10, "PT 10 buổi", 1, 3_000_000, 0);

        // Hóa đơn khách lẻ (member_id = null)
        Long invWalkIn = f.invoice(f.cn01, null, "PAID", 60_000, 0, LocalDateTime.of(2026, 11, 7, 11, 0));
        f.productInvoiceItem(invWalkIn, water, "Nước suối", 2, 30_000, 0);

        // Hóa đơn phí chuyển nhượng
        Long invTransfer = f.invoice(f.cn01, member, "PAID", 200_000, 0, LocalDateTime.of(2026, 11, 8, 12, 0));
        f.transferFeeInvoiceItem(invTransfer, "Phí chuyển nhượng", 200_000, 0);

        // Hóa đơn chi nhánh 2 -> không cộng vào chi nhánh 1
        Long invCn02 = f.invoice(f.cn02, null, "PAID", 90_000, 0, LocalDateTime.of(2026, 11, 8, 12, 0));
        f.productInvoiceItem(invCn02, water, "Nước suối CN2", 3, 30_000, 0);

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totals.packageRevenue").value(3_950_000))
            .andExpect(jsonPath("$.totals.productRevenue").value(60_000))
            .andExpect(jsonPath("$.totals.transferFeeRevenue").value(200_000))
            .andExpect(jsonPath("$.totals.total").value(4_210_000));
    }

    @Test
    @DisplayName("TC-F16.1.1-06a: gói ngừng bán INACTIVE và hóa đơn 0 đồng vẫn hiện; gói không bán không có dòng")
    void includesInactiveAndZeroPricePackages() throws Exception {
        Long member = f.member(f.cn01, "Hoàng Văn E");
        Long trial = f.pkg("TRIAL", "Tập thử", "TIME", null, 0, f.cn01, "INACTIVE");
        f.pkg("UNUSED", "Gói không bán", "TIME", null, 200_000, f.cn01, "ACTIVE");

        Long inv = f.invoice(f.cn01, member, "PAID", 0, 0, LocalDateTime.of(2026, 11, 12, 9, 0));
        f.packageInvoiceItem(inv, trial, "Tập thử", 4, 0, 0);

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(1)))
            .andExpect(jsonPath("$.rows[0].packageCode").value("TRIAL"))
            .andExpect(jsonPath("$.rows[0].quantity").value(4))
            .andExpect(jsonPath("$.rows[0].revenue").value(0));
    }

    @Test
    @DisplayName("TC-F16.1.1-07a: kỳ không có hóa đơn PAID trả danh sách rỗng và các dòng tổng bằng 0")
    void emptyPeriodReturnsZeroTotals() throws Exception {
        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", "2026-11-01")
                .param("to", "2026-11-30"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rows", hasSize(0)))
            .andExpect(jsonPath("$.totals.packageRevenue").value(0))
            .andExpect(jsonPath("$.totals.productRevenue").value(0))
            .andExpect(jsonPath("$.totals.transferFeeRevenue").value(0))
            .andExpect(jsonPath("$.totals.total").value(0));
    }
}
