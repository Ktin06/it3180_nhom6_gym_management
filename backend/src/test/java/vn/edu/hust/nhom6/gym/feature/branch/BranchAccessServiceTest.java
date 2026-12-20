package vn.edu.hust.nhom6.gym.feature.branch;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchAccessService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử {@link BranchAccessService#canServeVisitingMember(Long)} (F18 T004, research R5, BR-F18-07).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BranchAccessServiceTest {

    @Autowired BranchAccessService access;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;

    SaleFixtures sale;
    Long cn01;
    Long cn02;

    @BeforeEach
    void setUp() {
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        cn01 = sale.cn01;
        cn02 = sale.cn02;
    }

    @Test
    @DisplayName("TC-F18.7.2-01a: hội viên có gói toàn chuỗi (branch_id rỗng) loại TIME hoặc SESSION đang ACTIVE → true")
    void activeChainTimeOrSessionAllowed() {
        Long timeMember = sale.member("HV818001", "0988180001", cn01, "ACTIVE");
        Long chainTimePkg = sale.pkg("TCT1", "TIME", null, 900_000, null, "ACTIVE");
        sale.membership(timeMember, chainTimePkg, "TIME", null, "ACTIVE",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), null);

        Long sessionMember = sale.member("HV818002", "0988180002", cn01, "ACTIVE");
        Long chainSessionPkg = sale.pkg("TCS1", "SESSION", 10, 1_200_000, null, "ACTIVE");
        sale.membership(sessionMember, chainSessionPkg, "SESSION", null, "ACTIVE",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), 5);

        assertThat(access.canServeVisitingMember(timeMember)).isTrue();
        assertThat(access.canServeVisitingMember(sessionMember)).isTrue();
    }

    @Test
    @DisplayName("TC-F18.7.2-07a: hội viên có gói toàn chuỗi TIME hoặc SESSION đang FROZEN → vẫn trả true để quầy biết lý do")
    void frozenChainTimeOrSessionAllowed() {
        Long frozenTimeMember = sale.member("HV818003", "0988180003", cn01, "ACTIVE");
        Long chainTimePkg = sale.pkg("TCT2", "TIME", null, 900_000, null, "ACTIVE");
        sale.membership(frozenTimeMember, chainTimePkg, "TIME", null, "FROZEN",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), null);

        Long frozenSessionMember = sale.member("HV818004", "0988180004", cn01, "ACTIVE");
        Long chainSessionPkg = sale.pkg("TCS2", "SESSION", 10, 1_200_000, null, "ACTIVE");
        sale.membership(frozenSessionMember, chainSessionPkg, "SESSION", null, "FROZEN",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), 4);

        assertThat(access.canServeVisitingMember(frozenTimeMember)).isTrue();
        assertThat(access.canServeVisitingMember(frozenSessionMember)).isTrue();
    }

    @Test
    @DisplayName("TC-F18.7.2-03a: chỉ có gói riêng, gói toàn chuỗi UPCOMING/PENDING/EXPIRED, hoặc gói PT toàn chuỗi không có buổi hôm nay → false")
    void branchOnlyOrNonActiveOrPtChainDenied() {
        Long localOnly = sale.member("HV818005", "0988180005", cn01, "ACTIVE");
        Long localPkg = sale.pkg("LCL1", "TIME", null, 500_000, cn01, "ACTIVE");
        sale.membership(localOnly, localPkg, "TIME", cn01, "ACTIVE",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), null);

        Long upcomingChain = sale.member("HV818006", "0988180006", cn01, "ACTIVE");
        Long chainTimePkg = sale.pkg("TCT3", "TIME", null, 900_000, null, "ACTIVE");
        sale.membership(upcomingChain, chainTimePkg, "TIME", null, "UPCOMING",
            LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 30), null);

        Long pendingChain = sale.member("HV818007", "0988180007", cn01, "ACTIVE");
        sale.membership(pendingChain, chainTimePkg, "TIME", null, "PENDING",
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 30), null);

        Long expiredChain = sale.member("HV818008", "0988180008", cn01, "ACTIVE");
        sale.membership(expiredChain, chainTimePkg, "TIME", null, "EXPIRED",
            LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 30), null);

        Long ptChain = sale.member("HV818009", "0988180009", cn01, "ACTIVE");
        Long chainPtPkg = sale.pkg("TCPT1", "PT", 10, 3_000_000, null, "ACTIVE");
        sale.membership(ptChain, chainPtPkg, "PT", null, "ACTIVE",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31), 10);

        assertThat(access.canServeVisitingMember(localOnly)).isFalse();
        assertThat(access.canServeVisitingMember(upcomingChain)).isFalse();
        assertThat(access.canServeVisitingMember(pendingChain)).isFalse();
        assertThat(access.canServeVisitingMember(expiredChain)).isFalse();
        assertThat(access.canServeVisitingMember(ptChain)).isFalse();
        assertThat(access.canServeVisitingMemberAt(ptChain, cn02)).isFalse();
        assertThat(access.canServeVisitingMember(null)).isFalse();
        assertThat(access.canServeVisitingMember(999_999L)).isFalse();
    }
}
