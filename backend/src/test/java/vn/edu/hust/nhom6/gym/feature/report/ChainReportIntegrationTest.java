package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;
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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver;

/**
 * Kiểm thử tích hợp báo cáo toàn chuỗi F18 (T053, US-F18.8.1, BR-F18-12).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ChainReportIntegrationTest {
    private static final String FROM = "2026-11-01";
    private static final String TO = "2026-11-30";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    final ObjectMapper json = new ObjectMapper();

    ReportFixtures f;
    Long cn03;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 2, 10, 0));
        f = new ReportFixtures(jdbc, tokens);
        f.reset();
        jdbc.update("""
            INSERT INTO branches (code, name, open_time, close_time, status)
            VALUES ('CN03', 'Chi nhánh 3', '06:00', '22:00', 'INACTIVE')
            ON CONFLICT (code) DO UPDATE SET status = 'INACTIVE'""");
        cn03 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN03'", Long.class);
    }

    @Test
    @DisplayName("TC-F18.8.1-01a: doanh thu toàn chuỗi bằng tổng ba chi nhánh kể cả INACTIVE và hóa đơn khách lẻ")
    void chainPackageRevenueEqualsSumOfAllBranchesIncludingInactiveAndWalkIn() throws Exception {
        Long m1 = f.member(f.cn01, "Hội viên CN01");
        Long m2 = f.member(f.cn02, "Hội viên CN02");

        Long pkgCn01 = f.pkg("G-CN01", "Gói CN01", "TIME", null, 10_000_000, f.cn01, "ACTIVE");
        Long pkgCn02 = f.pkg("G-CN02", "Gói CN02", "TIME", null, 4_000_000, f.cn02, "ACTIVE");
        Long pkgCn03 = f.pkg("G-CN03", "Gói CN03", "TIME", null, 1_000_000, cn03, "ACTIVE");
        Long drink = f.product("SKU-W1", "Nước suối", 50_000);

        // CN01: 10tr gói + 50k hàng cho khách lẻ (member_id = NULL)
        Long inv1 = f.invoice(f.cn01, m1, "PAID", 10_000_000, 0, LocalDateTime.of(2026, 11, 5, 10, 0));
        f.packageInvoiceItem(inv1, pkgCn01, "Gói CN01", 1, 10_000_000, 0);
        Long invWalkIn = f.invoice(f.cn01, null, "PAID", 50_000, 0, LocalDateTime.of(2026, 11, 6, 10, 0));
        f.productInvoiceItem(invWalkIn, drink, "Nước suối", 1, 50_000, 0);

        // CN02: 4tr gói
        Long inv2 = f.invoice(f.cn02, m2, "PAID", 4_000_000, 0, LocalDateTime.of(2026, 11, 10, 10, 0));
        f.packageInvoiceItem(inv2, pkgCn02, "Gói CN02", 1, 4_000_000, 0);

        // CN03 (INACTIVE): 1tr gói (hóa đơn khách lẻ không gắn member)
        Long inv3 = f.invoice(cn03, null, "PAID", 1_000_000, 0, LocalDateTime.of(2026, 11, 15, 10, 0));
        f.packageInvoiceItem(inv3, pkgCn03, "Gói CN03", 1, 1_000_000, 0);

        JsonNode chain = getReport("/api/v1/reports/packages", null);
        JsonNode b1 = getReport("/api/v1/reports/packages", f.cn01);
        JsonNode b2 = getReport("/api/v1/reports/packages", f.cn02);
        JsonNode b3 = getReport("/api/v1/reports/packages", cn03);

        assertThat(chain.path("scope").asText()).isEqualTo("CHAIN");
        assertThat(chain.path("branch").isNull()).isTrue();
        assertThat(chain.path("totals").path("packageRevenue").asLong()).isEqualTo(15_000_000L);
        assertThat(chain.path("totals").path("productRevenue").asLong()).isEqualTo(50_000L);
        assertThat(chain.path("totals").path("total").asLong()).isEqualTo(15_050_000L);

        long sumPackage = b1.path("totals").path("packageRevenue").asLong()
            + b2.path("totals").path("packageRevenue").asLong()
            + b3.path("totals").path("packageRevenue").asLong();
        long sumTotal = b1.path("totals").path("total").asLong()
            + b2.path("totals").path("total").asLong()
            + b3.path("totals").path("total").asLong();
        assertThat(chain.path("totals").path("packageRevenue").asLong()).isEqualTo(sumPackage);
        assertThat(chain.path("totals").path("total").asLong()).isEqualTo(sumTotal);
    }

    @Test
    @DisplayName("TC-F18.8.1-02a: gói toàn chuỗi bán ở hai chi nhánh tính mỗi nơi một lượt, toàn chuỗi hai lượt")
    void chainPackageCountedOncePerSaleBranchAndSummedInChain() throws Exception {
        Long m1 = f.member(f.cn01, "HV Một");
        Long m2 = f.member(f.cn02, "HV Hai");
        Long tcPkg = f.pkg("TC-TIME-30", "Toàn chuỗi 30 ngày", "TIME", null, 900_000, null, "ACTIVE");

        Long inv1 = f.invoice(f.cn01, m1, "PAID", 900_000, 0, LocalDateTime.of(2026, 11, 8, 9, 0));
        f.packageInvoiceItem(inv1, tcPkg, "Toàn chuỗi 30 ngày", 1, 900_000, 0);

        Long inv2 = f.invoice(f.cn02, m2, "PAID", 900_000, 0, LocalDateTime.of(2026, 11, 12, 9, 0));
        f.packageInvoiceItem(inv2, tcPkg, "Toàn chuỗi 30 ngày", 1, 900_000, 0);

        JsonNode b1 = getReport("/api/v1/reports/packages", f.cn01);
        JsonNode b2 = getReport("/api/v1/reports/packages", f.cn02);
        JsonNode chain = getReport("/api/v1/reports/packages", null);

        assertThat(b1.path("rows")).hasSize(1);
        assertThat(b1.path("rows").get(0).path("quantity").asLong()).isEqualTo(1L);
        assertThat(b2.path("rows")).hasSize(1);
        assertThat(b2.path("rows").get(0).path("quantity").asLong()).isEqualTo(1L);
        assertThat(chain.path("rows")).hasSize(1);
        assertThat(chain.path("rows").get(0).path("packageCode").asText()).isEqualTo("TC-TIME-30");
        assertThat(chain.path("rows").get(0).path("quantity").asLong()).isEqualTo(2L);
        assertThat(chain.path("rows").get(0).path("revenue").asLong()).isEqualTo(1_800_000L);
    }

    @Test
    @DisplayName("TC-F18.8.1-03a: tỷ lệ giữ chân toàn chuỗi có mẫu số bằng tổng các chi nhánh và tính cả gia hạn ở chi nhánh khác")
    void chainRetentionSumsExpiredAndCountsCrossBranchRenewal() throws Exception {
        Long m1 = f.member(f.cn01, "HV Gia hạn chéo");
        Long m2 = f.member(f.cn02, "HV Không gia hạn");

        Long localTime = f.pkg("T-CN01", "TIME CN01", "TIME", null, 500_000, f.cn01, "ACTIVE");
        Long chainTime = f.pkg("TC-TIME", "TIME Toàn chuỗi", "TIME", null, 900_000, null, "ACTIVE");
        Long localSession = f.pkg("S-CN02", "SESSION CN02", "SESSION", 10, 800_000, f.cn02, "ACTIVE");

        // Gói TIME bán ở CN01 hết hạn 10/11
        Long invOld = f.invoice(f.cn01, m1, "PAID", 500_000, 0, LocalDateTime.of(2026, 10, 10, 9, 0));
        Long itemOld = f.packageInvoiceItem(invOld, localTime, "TIME CN01", 1, 500_000, 0);
        f.membership(m1, localTime, "TIME", f.cn01, f.cn01, itemOld,
            LocalDate.of(2026, 10, 11), LocalDate.of(2026, 11, 10), "EXPIRED");

        // Gia hạn bằng gói TIME toàn chuỗi mua ở CN02 sau 10 ngày (start 20/11)
        Long invRenew = f.invoice(f.cn02, m1, "PAID", 900_000, 0, LocalDateTime.of(2026, 11, 20, 9, 0));
        Long itemRenew = f.packageInvoiceItem(invRenew, chainTime, "TIME Toàn chuỗi", 1, 900_000, 0);
        f.membership(m1, chainTime, "TIME", null, f.cn02, itemRenew,
            LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 20), "ACTIVE");

        // Gói SESSION bán ở CN02 hết hạn 15/11, chưa gia hạn
        Long invSess = f.invoice(f.cn02, m2, "PAID", 800_000, 0, LocalDateTime.of(2026, 10, 15, 9, 0));
        Long itemSess = f.packageInvoiceItem(invSess, localSession, "SESSION CN02", 1, 800_000, 0);
        f.membership(m2, localSession, "SESSION", f.cn02, f.cn02, itemSess,
            LocalDate.of(2026, 10, 16), LocalDate.of(2026, 11, 15), "EXPIRED");

        JsonNode b1 = getReport("/api/v1/reports/retention", f.cn01);
        JsonNode b2 = getReport("/api/v1/reports/retention", f.cn02);
        JsonNode chain = getReport("/api/v1/reports/retention", null);

        assertThat(chain.path("scope").asText()).isEqualTo("CHAIN");
        assertThat(chain.path("total").path("expired").asLong()).isEqualTo(2L);
        assertThat(chain.path("total").path("renewed").asLong()).isEqualTo(1L);
        assertThat(chain.path("total").path("rate").asDouble()).isEqualTo(50.0);
        assertThat(chain.path("total").path("expired").asLong()).isEqualTo(
            b1.path("total").path("expired").asLong() + b2.path("total").path("expired").asLong());
    }

    @Test
    @DisplayName("TC-F18.8.1-04a: báo cáo huấn luyện viên và theo lớp toàn chuỗi cộng đúng các chi nhánh và dùng nhãn Toàn chuỗi cho xuất file")
    void chainTrainerAndClassReportsSumBranchesAndUseChainDisplayLabel() throws Exception {
        Long pt1 = f.trainerStaff(f.cn01, "PT01", "HLV Một", "ACTIVE");
        Long pt2 = f.trainerStaff(f.cn02, "PT02", "HLV Hai", "ACTIVE");
        Long m1 = f.member(f.cn01, "HV Một");
        Long m2 = f.member(f.cn02, "HV Hai");
        Long ptPkg = f.pkg("PT-10", "PT 10 buổi", "PT", 10, 3_000_000, null, "ACTIVE");
        Long mem1 = f.membership(m1, ptPkg, "PT", null, f.cn01, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");
        Long mem2 = f.membership(m2, ptPkg, "PT", null, f.cn02, null,
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), "ACTIVE");

        f.ptSession(pt1, m1, mem1, f.cn01,
            LocalDateTime.of(2026, 11, 10, 9, 0), LocalDateTime.of(2026, 11, 10, 10, 0),
            "DONE", 200_000, LocalDateTime.of(2026, 11, 10, 10, 5));
        f.ptSession(pt2, m2, mem2, f.cn02,
            LocalDateTime.of(2026, 11, 12, 9, 0), LocalDateTime.of(2026, 11, 12, 10, 0),
            "DONE", 300_000, LocalDateTime.of(2026, 11, 12, 10, 5));

        Long yoga = f.classType("Yoga");
        Long r1 = f.room(f.cn01, "Phòng 1", 10);
        Long r2 = f.room(f.cn02, "Phòng 2", 15);
        Long sch1 = f.classSchedule(f.cn01, yoga, pt1, r1, 10);
        Long sch2 = f.classSchedule(f.cn02, yoga, pt2, r2, 15);
        Long cs1 = f.classSession(sch1, yoga, f.cn01, pt1, r1, LocalDate.of(2026, 11, 11),
            LocalDateTime.of(2026, 11, 11, 8, 0), LocalDateTime.of(2026, 11, 11, 9, 0), 10, "SCHEDULED");
        Long cs2 = f.classSession(sch2, yoga, f.cn02, pt2, r2, LocalDate.of(2026, 11, 13),
            LocalDateTime.of(2026, 11, 13, 8, 0), LocalDateTime.of(2026, 11, 13, 9, 0), 15, "SCHEDULED");
        f.classBooking(cs1, m1, "ATTENDED");
        f.classBooking(cs2, m2, "ATTENDED");

        JsonNode trainersChain = getReport("/api/v1/reports/trainers", null);
        JsonNode trainersB1 = getReport("/api/v1/reports/trainers", f.cn01);
        JsonNode trainersB2 = getReport("/api/v1/reports/trainers", f.cn02);

        assertThat(trainersChain.path("scope").asText()).isEqualTo("CHAIN");
        assertThat(trainersChain.path("branch").isNull()).isTrue();
        assertThat(sumField(trainersChain.path("rows"), "ptDone"))
            .isEqualTo(sumField(trainersB1.path("rows"), "ptDone") + sumField(trainersB2.path("rows"), "ptDone"))
            .isEqualTo(2L);
        assertThat(sumField(trainersChain.path("rows"), "commission"))
            .isEqualTo(sumField(trainersB1.path("rows"), "commission") + sumField(trainersB2.path("rows"), "commission"))
            .isEqualTo(500_000L);

        JsonNode classesChain = getReport("/api/v1/reports/classes", null);
        JsonNode classesB1 = getReport("/api/v1/reports/classes", f.cn01);
        JsonNode classesB2 = getReport("/api/v1/reports/classes", f.cn02);

        assertThat(classesChain.path("scope").asText()).isEqualTo("CHAIN");
        assertThat(classesChain.path("rows")).hasSize(1);
        assertThat(classesChain.path("rows").get(0).path("sessions").asLong())
            .isEqualTo(classesB1.path("rows").get(0).path("sessions").asLong()
                + classesB2.path("rows").get(0).path("sessions").asLong())
            .isEqualTo(2L);
        assertThat(classesChain.path("rows").get(0).path("capacity").asLong()).isEqualTo(25L);
        assertThat(classesChain.path("rows").get(0).path("attended").asLong()).isEqualTo(2L);

        // Nhãn dùng cho tiêu đề file xuất khi scope=CHAIN (BR-F16-11, T055)
        assertThat(ReportScopeResolver.displayBranchName(null)).isEqualTo("Toàn chuỗi");
    }

    @Test
    @DisplayName("TC-F18.8.1-05a: quản lý CN01 không có phạm vi toàn chuỗi, dù bỏ trống hay gửi branchId=CN02 đều chỉ trả CN01")
    void managerCannotViewChainScope() throws Exception {
        Long m1 = f.member(f.cn01, "HV CN01");
        Long m2 = f.member(f.cn02, "HV CN02");
        Long pkg1 = f.pkg("M-CN01", "Gói CN01", "TIME", null, 1_000_000, f.cn01, "ACTIVE");
        Long pkg2 = f.pkg("M-CN02", "Gói CN02", "TIME", null, 2_000_000, f.cn02, "ACTIVE");
        Long inv1 = f.invoice(f.cn01, m1, "PAID", 1_000_000, 0, LocalDateTime.of(2026, 11, 5, 10, 0));
        f.packageInvoiceItem(inv1, pkg1, "Gói CN01", 1, 1_000_000, 0);
        Long inv2 = f.invoice(f.cn02, m2, "PAID", 2_000_000, 0, LocalDateTime.of(2026, 11, 5, 10, 0));
        f.packageInvoiceItem(inv2, pkg2, "Gói CN02", 1, 2_000_000, 0);

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", FROM)
                .param("to", TO))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("BRANCH"))
            .andExpect(jsonPath("$.branch.code").value("CN01"))
            .andExpect(jsonPath("$.totals.packageRevenue").value(1_000_000));

        mvc.perform(get("/api/v1/reports/packages").with(f.managerCn01())
                .param("from", FROM)
                .param("to", TO)
                .param("branchId", String.valueOf(f.cn02)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scope").value("BRANCH"))
            .andExpect(jsonPath("$.branch.code").value("CN01"))
            .andExpect(jsonPath("$.totals.packageRevenue").value(1_000_000));
    }

    private JsonNode getReport(String endpoint, Long branchId) throws Exception {
        var req = get(endpoint).with(f.owner()).param("from", FROM).param("to", TO);
        if (branchId != null) {
            req = req.param("branchId", String.valueOf(branchId));
        }
        String body = mvc.perform(req)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
        return json.readTree(body);
    }

    private static long sumField(JsonNode array, String field) {
        long total = 0L;
        for (JsonNode node : array) {
            total += node.path(field).asLong();
        }
        return total;
    }
}
