package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hust.nhom6.gym.TestcontainersConfiguration;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures.StaffAccount;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PayrollConcurrencyIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    @Autowired
    MutableClock clock;

    @Autowired
    PlatformTransactionManager transactions;

    HrFixtures fx;
    StaffAccount ql1;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 8, 0));
        fx = new HrFixtures(jdbc, tokens);
        fx.reset();
        ql1 = fx.staff("ql1@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "NV001", "Lê Thu Hà", "0901111111", 12_000_000, null, "ACTIVE");
        fx.staff("lt1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "NV002", "Nguyễn Bình", "0902222222", 5_000_000, null, "ACTIVE");
        fx.staff("hlv1@gym.vn", UserRole.TRAINER, fx.cn01, "NV004", "Trần Văn An", "0903333333", 6_000_000, new BigDecimal("0.1000"), "ACTIVE");
    }

    @Test
    @DisplayName("TC-F13.5.2-07a: Hai luồng chốt bảng lương cùng lúc chỉ một trả 200 và một trả 422 đã chốt")
    void concurrentConfirmAllowsOnlyOneWinner() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> task = () -> {
                ready.countDown();
                start.await();
                return mvc.perform(post("/api/v1/hr/payrolls/confirm")
                                .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"month\": \"2026-11\"}"))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            };

            Future<Integer> f1 = pool.submit(task);
            Future<Integer> f2 = pool.submit(task);
            ready.await();
            start.countDown();

            List<Integer> statuses = List.of(f1.get(), f2.get());
            assertThat(statuses).containsExactlyInAnyOrder(200, 422);
            assertThat(fx.count("payrolls")).isEqualTo(3);

            long confirmedCount = jdbc.queryForObject(
                    "SELECT count(*) FROM payrolls WHERE month = '2026-11' AND status = 'CONFIRMED'", Long.class);
            assertThat(confirmedCount).isEqualTo(3);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("TC-F13.5.2-11a: Chấm công đang ghi dở thì chốt phải chờ, rồi tính ca vắng đó vào khấu trừ")
    void confirmWaitsForAttendanceInFlight() throws Exception {
        Long staffId = receptionistId();
        Long shiftId = novemberShift(staffId);
        calculateNovember();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> calls = new ArrayList<>();
            new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                // Giữ dòng nhân viên để lượt chấm công dừng ở bước ghi, khi đã giữ khóa chi nhánh.
                jdbc.queryForList("SELECT id FROM staff WHERE id = ? FOR UPDATE", staffId);
                calls.add(pool.submit(() -> markAbsent(shiftId)));
                assertStillRunning(calls.get(0));
                calls.add(pool.submit(this::confirmNovember));
                assertStillRunning(calls.get(1));
            });

            assertThat(calls.get(0).get(10, TimeUnit.SECONDS)).isEqualTo(200);
            assertThat(calls.get(1).get(10, TimeUnit.SECONDS)).isEqualTo(200);
            assertThat(jdbc.queryForObject("SELECT deduction FROM payrolls WHERE staff_id = ?", Integer.class, staffId))
                    .isPositive();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("TC-F13.5.2-11b: Chốt đang chạy thì chấm công phải chờ rồi bị từ chối")
    void attendanceWaitsForConfirmInFlight() throws Exception {
        Long shiftId = novemberShift(receptionistId());
        calculateNovember();
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            List<Future<Integer>> calls = new ArrayList<>();
            new TransactionTemplate(transactions).executeWithoutResult(tx -> {
                jdbc.queryForList("SELECT id FROM branches WHERE id = ? FOR UPDATE", fx.cn01);
                jdbc.update("UPDATE payrolls SET status = 'CONFIRMED' WHERE month = '2026-11'");
                calls.add(pool.submit(() -> markAbsent(shiftId)));
                assertStillRunning(calls.get(0));
            });

            assertThat(calls.get(0).get(10, TimeUnit.SECONDS)).isEqualTo(422);
            assertThat(fx.count("attendances")).isZero();
        } finally {
            pool.shutdownNow();
        }
    }

    private static void assertStillRunning(Future<?> call) {
        assertThatThrownBy(() -> call.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
    }

    private Long receptionistId() {
        return jdbc.queryForObject("SELECT id FROM staff WHERE staff_code = 'NV002'", Long.class);
    }

    private Long novemberShift(Long staffId) {
        return jdbc.queryForObject(
                "INSERT INTO shifts (staff_id, branch_id, start_at, end_at, created_by) "
                        + "VALUES (?, ?, '2026-11-05T01:00:00Z', '2026-11-05T05:00:00Z', ?) RETURNING id",
                Long.class, staffId, fx.cn01, ql1.userId());
    }

    private void calculateNovember() throws Exception {
        mvc.perform(post("/api/v1/hr/payrolls/calculate")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andExpect(status().isOk());
    }

    private int confirmNovember() throws Exception {
        return mvc.perform(post("/api/v1/hr/payrolls/confirm")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\": \"2026-11\"}"))
                .andReturn().getResponse().getStatus();
    }

    private int markAbsent(Long shiftId) throws Exception {
        return mvc.perform(put("/api/v1/hr/shifts/" + shiftId + "/attendance")
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ABSENT\"}"))
                .andReturn().getResponse().getStatus();
    }
}
