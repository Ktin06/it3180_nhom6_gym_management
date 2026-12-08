package vn.edu.hust.nhom6.gym.feature.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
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

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;

/** Kiểm thử tích hợp bán và gia hạn gói toàn chuỗi (US-F18.7.1, T036). */
@SpringBootTest(properties = "app.scheduling.enabled=false")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ChainPackageSaleIntegrationTest {
    static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;
    @Autowired JsonMapper json;

    SaleFixtures f;
    Long receptionistCn02;
    Long memberCn02;
    Long chainTimePkg;
    Long cn01TimePkg;
    Long cn02TimePkg;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 8, 9, 0));
        f = new SaleFixtures(jdbc, tokens);
        f.reset();
        receptionistCn02 = f.staff("lt-cn02-sale@example.com", UserRole.RECEPTIONIST, f.cn02);
        memberCn02 = f.member("HV000201", "0912000201", f.cn02, "ACTIVE");
        chainTimePkg = f.pkg("TC-TIME-30", "TIME", null, 900_000, null, "ACTIVE");
        cn01TimePkg = f.pkg("CN01-TIME-30", "TIME", null, 500_000, f.cn01, "ACTIVE");
        cn02TimePkg = f.pkg("CN02-TIME-30", "TIME", null, 500_000, f.cn02, "ACTIVE");
    }

    @Test
    @DisplayName("TC-F18.7.1-01a: Lễ tân CN02 bán TC-TIME-30, thu tiền -> memberships.branch_id rỗng, sold_branch_id và invoices.branch_id = CN02")
    void receptionistSellsChainPackageWithNullBranchAndCn02SoldBranch() throws Exception {
        Long invoiceId = createInvoice(memberCn02, chainTimePkg);
        payInvoice(invoiceId);

        Map<String, Object> mem = jdbc.queryForMap(
            "SELECT status, branch_id, sold_branch_id FROM memberships WHERE member_id = ?", memberCn02);
        assertThat(mem.get("status")).isEqualTo("ACTIVE");
        assertThat(mem.get("branch_id")).isNull();
        assertThat(((Number) mem.get("sold_branch_id")).longValue()).isEqualTo(f.cn02);

        Long invoiceBranch = jdbc.queryForObject(
            "SELECT branch_id FROM invoices WHERE id = ?", Long.class, invoiceId);
        assertThat(invoiceBranch).isEqualTo(f.cn02);
    }

    @Test
    @DisplayName("TC-F18.7.1-02a: Lễ tân CN02 lập hóa đơn với gói riêng CN01 bị từ chối 422")
    void receptionistCannotSellOtherBranchPrivatePackage() throws Exception {
        String body = json.writeValueAsString(Map.of(
            "memberId", memberCn02,
            "items", List.of(Map.of("itemType", "PACKAGE", "packageId", cn01TimePkg, "quantity", 1))));
        mvc.perform(post("/api/v1/invoices").with(f.bearer(receptionistCn02, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnprocessableContent())
            .andExpect(jsonPath("$.detail").value("Gói tập này không áp dụng tại chi nhánh của bạn."));
    }

    @Test
    @DisplayName("TC-F18.7.1-03a: Hội viên có gói TIME riêng CN02 ACTIVE vẫn mua thêm được gói TIME toàn chuỗi; cả hai ACTIVE")
    void memberCanHoldActiveBranchPackageAndActiveChainPackageSimultaneously() throws Exception {
        f.membership(memberCn02, cn02TimePkg, "TIME", f.cn02, "ACTIVE", TODAY, TODAY.plusDays(29), null);

        Long invoiceId = createInvoice(memberCn02, chainTimePkg);
        payInvoice(invoiceId);

        List<String> statuses = jdbc.queryForList(
            "SELECT status FROM memberships WHERE member_id = ? ORDER BY id", String.class, memberCn02);
        assertThat(statuses).containsExactly("ACTIVE", "ACTIVE");
    }

    @Test
    @DisplayName("TC-F18.7.1-04a: Gia hạn gói toàn chuỗi -> UPCOMING từ ngày sau end_date, không vi phạm uq_one_active_per_type")
    void renewingChainPackageCreatesUpcomingAfterEndDate() throws Exception {
        LocalDate endDate = LocalDate.of(2026, 12, 31);
        f.membership(memberCn02, chainTimePkg, "TIME", null, "ACTIVE", LocalDate.of(2026, 12, 2), endDate, null);

        Long invoiceId = createInvoice(memberCn02, chainTimePkg);
        payInvoice(invoiceId);

        Map<String, Object> upcoming = jdbc.queryForMap(
            "SELECT status, start_date, branch_id FROM memberships WHERE member_id = ? AND status = 'UPCOMING'",
            memberCn02);
        assertThat(upcoming.get("status")).isEqualTo("UPCOMING");
        assertThat(((java.sql.Date) upcoming.get("start_date")).toLocalDate()).isEqualTo(endDate.plusDays(1));
        assertThat(upcoming.get("branch_id")).isNull();
    }

    private Long createInvoice(Long memberId, Long packageId) throws Exception {
        String body = json.writeValueAsString(Map.of(
            "memberId", memberId,
            "items", List.of(Map.of("itemType", "PACKAGE", "packageId", packageId, "quantity", 1))));
        var res = mvc.perform(post("/api/v1/invoices").with(f.bearer(receptionistCn02, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andReturn();
        return json.readTree(res.getResponse().getContentAsString()).get("invoiceId").asLong();
    }

    private void payInvoice(Long invoiceId) throws Exception {
        mvc.perform(post("/api/v1/invoices/{id}/payments", invoiceId)
                .with(f.bearer(receptionistCn02, UserRole.RECEPTIONIST))
                .contentType(MediaType.APPLICATION_JSON).content("{\"method\":\"CASH\"}"))
            .andExpect(status().isOk());
    }
}
