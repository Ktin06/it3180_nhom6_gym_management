package vn.edu.hust.nhom6.gym.feature.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/** Kiểm thử trừ buổi gói SESSION toàn chuỗi qua API F4 (US-F18.7.2, T037). */
@SpringBootTest(properties = "app.scheduling.enabled=false")
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class ChainSessionDeductionTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures f;
    Long receptionistCn01;
    Long receptionistCn02;
    Long memberId;
    Long branchSessionPkg;
    Long chainSessionPkg;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 8, 30));
        DatabaseCleaner.truncate(
            jdbc, "checkins", "users", "staff", "members", "packages", "memberships", "invoices", "invoice_items");
        f = new SaleFixtures(jdbc, tokens);
        f.reset();
        receptionistCn01 = f.staff("lt-cn01-deduct@example.com", UserRole.RECEPTIONIST, f.cn01);
        receptionistCn02 = f.staff("lt-cn02-deduct@example.com", UserRole.RECEPTIONIST, f.cn02);
        memberId = f.member("HV000301", "0912000301", f.cn01, "ACTIVE");
        branchSessionPkg = f.pkg("CN01-SES-10", "SESSION", 10, 800_000, f.cn01, "ACTIVE");
        chainSessionPkg = f.pkg("TC-SES-10", "SESSION", 10, 1_200_000, null, "ACTIVE");
    }

    @Test
    @DisplayName("TC-F18.7.2-05a: Gói SESSION toàn chuỗi check-in CN01 rồi CN02 cùng ngày chỉ trừ một buổi")
    void chainSessionDeductsOncePerDayAcrossBranches() throws Exception {
        Long chainSession = f.membership(
            memberId, chainSessionPkg, "SESSION", null, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 5);

        checkin(f.bearer(receptionistCn01, UserRole.RECEPTIONIST), memberId)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.appliedMembership.id").value(chainSession))
            .andExpect(jsonPath("$.appliedMembership.sessionDeducted").value(true));

        clock.setVn(LocalDateTime.of(2026, 12, 5, 17, 0));
        checkin(f.bearer(receptionistCn02, UserRole.RECEPTIONIST), memberId)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.appliedMembership.id").value(chainSession))
            .andExpect(jsonPath("$.appliedMembership.sessionDeducted").value(false));

        Integer remaining = jdbc.queryForObject(
            "SELECT remaining_sessions FROM memberships WHERE id = ?", Integer.class, chainSession);
        assertThat(remaining).isEqualTo(4);
    }

    @Test
    @DisplayName("TC-F18.7.2-08a: Có cả gói SESSION riêng và toàn chuỗi thì trừ gói hết hạn sớm hơn")
    void deductsEarlierExpiringSessionPackageBetweenBranchAndChain() throws Exception {
        Long branchSession = f.membership(
            memberId, branchSessionPkg, "SESSION", f.cn01, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 5);
        Long chainSession = f.membership(
            memberId, chainSessionPkg, "SESSION", null, "ACTIVE",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20), 10);

        checkin(f.bearer(receptionistCn01, UserRole.RECEPTIONIST), memberId)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.appliedMembership.id").value(chainSession))
            .andExpect(jsonPath("$.appliedMembership.sessionDeducted").value(true));

        Integer branchRemaining = jdbc.queryForObject(
            "SELECT remaining_sessions FROM memberships WHERE id = ?", Integer.class, branchSession);
        Integer chainRemaining = jdbc.queryForObject(
            "SELECT remaining_sessions FROM memberships WHERE id = ?", Integer.class, chainSession);
        assertThat(branchRemaining).isEqualTo(5);
        assertThat(chainRemaining).isEqualTo(9);
    }

    private ResultActions checkin(RequestPostProcessor auth, Long targetMemberId) throws Exception {
        return mvc.perform(post("/api/v1/checkins").with(auth)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"memberId\": " + targetMemberId + "}"));
    }
}
