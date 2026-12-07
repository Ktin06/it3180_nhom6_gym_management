package vn.edu.hust.nhom6.gym.feature.membershipchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import vn.edu.hust.nhom6.gym.DatabaseCleaner;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.JwtTestSupport;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Kiểm thử đồng thời US-F15.2.1 (T016: TC-F15.2.1-07b).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MembershipFreezeConcurrencyIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);
    private static final LocalDateTime NOW_VN = TODAY.atTime(9, 0);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private Long cn01;
    private Long manager1Id;
    private Long manager2Id;
    private Long receptionistId;
    private Long membershipId;
    private Long freezeId;

    @BeforeEach
    void setUp() {
        clock.setVn(NOW_VN);
        truncateAll();
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code = 'CN01'");
        cn01 = jdbc.queryForObject("SELECT id FROM branches WHERE code = 'CN01'", Long.class);

        manager1Id = createUser("ql1.conc@gym.vn", UserRole.BRANCH_MANAGER);
        manager2Id = createUser("ql2.conc@gym.vn", UserRole.BRANCH_MANAGER);
        receptionistId = createUser("lt.conc@gym.vn", UserRole.RECEPTIONIST);
        createStaff(manager1Id, cn01, "Quản lý 1");
        createStaff(manager2Id, cn01, "Quản lý 2");
        createStaff(receptionistId, cn01, "Lễ tân");

        Long memberId = jdbc.queryForObject("""
            INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
            VALUES (?, 'HV015020', 'Hội viên Conc', '0915000020', 'ACTIVE') RETURNING id
            """, Long.class, cn01);
        Long pkgId = jdbc.queryForObject("""
            INSERT INTO packages (branch_id, code, name, type, duration_days, price, status)
            VALUES (?, 'F15C_TIME', 'Gói Conc', 'TIME', 90, 500000, 'ACTIVE') RETURNING id
            """, Long.class, cn01);
        membershipId = jdbc.queryForObject("""
            INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id, start_date, end_date, freeze_count, status)
            VALUES (?, ?, 'TIME', ?, ?, ?, ?, 0, 'ACTIVE') RETURNING id
            """, Long.class, memberId, pkgId, cn01, cn01, TODAY.minusDays(5), LocalDate.of(2026, 12, 31));
        freezeId = jdbc.queryForObject("""
            INSERT INTO membership_freezes (membership_id, requested_by, from_date, to_date, status)
            VALUES (?, ?, ?, ?, 'PENDING') RETURNING id
            """, Long.class, membershipId, receptionistId, TODAY.plusDays(1), TODAY.plusDays(10));
    }

    @AfterEach
    void tearDown() {
        truncateAll();
    }

    @Test
    @DisplayName("TC-F15.2.1-07b: Hai quản lý duyệt cùng lúc — một người 200, một người 409, end_date chỉ cộng 1 lần")
    void concurrentApproveOnlySucceedsOnce() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> task1 = () -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                        .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(manager1Id, "ql1.conc@gym.vn", UserRole.BRANCH_MANAGER)))
                    .andReturn().getResponse().getStatus();
            };
            Callable<Integer> task2 = () -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/membership-freezes/{id}/approve", freezeId)
                        .header(HttpHeaders.AUTHORIZATION, JwtTestSupport.bearerToken(manager2Id, "ql2.conc@gym.vn", UserRole.BRANCH_MANAGER)))
                    .andReturn().getResponse().getStatus();
            };

            Future<Integer> f1 = pool.submit(task1);
            Future<Integer> f2 = pool.submit(task2);
            ready.await();
            start.countDown();
            statuses.add(f1.get());
            statuses.add(f2.get());
        }

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        LocalDate endDate = jdbc.queryForObject("SELECT end_date FROM memberships WHERE id = ?", LocalDate.class, membershipId);
        Integer freezeCount = jdbc.queryForObject("SELECT freeze_count FROM memberships WHERE id = ?", Integer.class, membershipId);
        assertThat(endDate).isEqualTo(LocalDate.of(2027, 1, 10)); // +10 ngày đúng 1 lần
        assertThat(freezeCount).isEqualTo(1);
    }

    private void truncateAll() {
        DatabaseCleaner.truncate(jdbc,
            "membership_freezes",
            "membership_transfers",
            "memberships",
            "packages",
            "audit_logs",
            "staff",
            "members",
            "users");
    }

    private Long createUser(String email, UserRole role) {
        return jdbc.queryForObject(
            "INSERT INTO users (email, password_hash, role) VALUES (?, 'test-only', ?) RETURNING id",
            Long.class, email, role.name());
    }

    private void createStaff(Long userId, Long branchId, String fullName) {
        jdbc.update("INSERT INTO staff (user_id, branch_id, staff_code, full_name) VALUES (?, ?, ?, ?)",
            userId, branchId, "NV" + userId, fullName);
    }
}
