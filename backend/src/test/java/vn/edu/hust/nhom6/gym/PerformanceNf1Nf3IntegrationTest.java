package vn.edu.hust.nhom6.gym;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.MutableClockConfiguration;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Đo hiệu năng phi chức năng NF1 và NF3 (S3-53, Issue #341):
 * <ul>
 *   <li>NF1: Tra cứu hội viên và check-in thủ công trên nền 10.000 hội viên (&lt; 2s).</li>
 *   <li>NF1 (F17 T049): Danh sách nhật ký 31 ngày trên nền 100.000 dòng {@code audit_logs} (&lt; 2s).</li>
 *   <li>NF1 (F19 T044): Thành tích và bảng xếp hạng trên nền 10.000 hội viên (&lt; 2s).</li>
 *   <li>NF3: 100 người dùng gửi yêu cầu đồng thời (100% thành công, 0 lỗi).</li>
 * </ul>
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class PerformanceNf1Nf3IntegrationTest {

    private static final long NF1_LIMIT_MS = 2_000L;

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    @Autowired
    MutableClock clock;

    SaleFixtures fx;
    Long ownerUserId;
    Long receptionistUserId;
    Long memberUserId;
    Long sampleCheckinMemberId;
    List<Long> checkinMemberIds;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 12, 10, 0));
        fx = new SaleFixtures(jdbc, tokens);
        fx.reset();
        DatabaseCleaner.truncate(jdbc, "audit_logs", "checkins", "member_badges");
        jdbc.update("UPDATE branches SET status = 'ACTIVE', open_time = '05:30', close_time = '22:00' WHERE id = ?", fx.cn01);

        ownerUserId = fx.staff("owner.nf1@example.com", UserRole.SUPER_ADMIN, null);
        receptionistUserId = fx.staff("lt.nf1@example.com", UserRole.RECEPTIONIST, fx.cn01);
        memberUserId = fx.staff("hv.nf1@example.com", UserRole.MEMBER, null);

        // 1. Seed 10.000 hội viên theo đúng dải HV970000..HV979999 của scripts/seed-nf1-members.sql
        jdbc.update("""
                INSERT INTO members (home_branch_id, member_code, full_name, phone, status)
                SELECT ?, 'HV' || (970000 + n), 'Hội viên NF1 ' || n, '097000' || lpad(n::text, 4, '0'), 'ACTIVE'
                FROM generate_series(0, 9999) n
                """, fx.cn01);

        Long timePkgId = fx.pkg("NF1TIME", "TIME", null, 500_000, fx.cn01, "ACTIVE");
        checkinMemberIds = jdbc.queryForList("""
                SELECT id FROM members
                WHERE member_code BETWEEN 'HV970000' AND 'HV970019'
                ORDER BY member_code
                """, Long.class);
        sampleCheckinMemberId = checkinMemberIds.get(0);
        jdbc.update("UPDATE members SET user_id = ? WHERE id = ?", memberUserId, sampleCheckinMemberId);

        // Seed gói TIME cho 500 hội viên đầu (20 hội viên đầu dùng đo check-in, 500 hội viên có lịch sử check-in cho F19)
        jdbc.update("""
                INSERT INTO memberships (member_id, package_id, package_type, branch_id, sold_branch_id,
                    start_date, end_date, status)
                SELECT m.id, ?, 'TIME', ?, ?, '2026-12-01', '2026-12-31', 'ACTIVE'
                FROM members m
                WHERE m.member_code BETWEEN 'HV970000' AND 'HV970499'
                """, timePkgId, fx.cn01, fx.cn01);

        // Seed lịch sử check-in cho 500 hội viên đầu để bảng xếp hạng F19 có dữ liệu phân hạng thực tế
        jdbc.update("""
                INSERT INTO checkins (member_id, membership_id, branch_id, created_by, method, checkin_date, checked_in_at)
                SELECT ms.member_id, ms.id, ?, ?, 'MANUAL',
                       DATE '2026-12-11' - g.d,
                       TIMESTAMPTZ '2026-12-11 03:00:00Z' - ((g.d || ' days')::interval)
                FROM memberships ms
                CROSS JOIN generate_series(0, 4) g(d)
                WHERE (ms.member_id + g.d) % 2 = 0
                """, fx.cn01, receptionistUserId);

        // 2. Seed 100.000 dòng audit_logs rải đều trong 60 ngày gần nhất (F17 T049)
        jdbc.update("""
                INSERT INTO audit_logs (user_id, branch_id, action, entity, entity_id, created_at, updated_at)
                SELECT ?, ?, CASE WHEN n % 3 = 0 THEN 'UPDATE' WHEN n % 3 = 1 THEN 'CREATE' ELSE 'DEACTIVATE' END,
                       CASE WHEN n % 2 = 0 THEN 'packages' ELSE 'members' END,
                       n,
                       TIMESTAMPTZ '2026-12-12 03:00:00Z' - ((n % 60) || ' days')::interval - ((n % 86400) || ' seconds')::interval,
                       TIMESTAMPTZ '2026-12-12 03:00:00Z' - ((n % 60) || ' days')::interval
                FROM generate_series(1, 100000) n
                """, ownerUserId, fx.cn01);

        jdbc.execute("ANALYZE members, memberships, checkins, audit_logs");
    }

    @Test
    @DisplayName("S3-53: Đo hiệu năng NF1 (10k hội viên, check-in, 100k audit_logs, F19) và NF3 (100 người dùng đồng thời)")
    void measureNf1AndNf3Benchmarks() throws Exception {
        long memberCount = jdbc.queryForObject("SELECT count(*) FROM members", Long.class);
        long auditCount = jdbc.queryForObject("SELECT count(*) FROM audit_logs", Long.class);
        assertThat(memberCount).isEqualTo(10_000L);
        assertThat(auditCount).isEqualTo(100_000L);

        // Warm-up JVM & Hibernate/HikariCP
        mvc.perform(get("/api/v1/members").param("keyword", "HV970001")
                        .with(fx.bearer(receptionistUserId, UserRole.RECEPTIONIST)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/audit-logs").param("fromDate", "2026-11-12").param("toDate", "2026-12-12")
                        .with(fx.bearer(ownerUserId, UserRole.SUPER_ADMIN)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/me/leaderboard")
                        .with(fx.bearer(memberUserId, UserRole.MEMBER)))
                .andExpect(status().isOk());

        // 1. NF1: Tra cứu danh sách hội viên (10.000 bản ghi)
        List<Long> memberSearchMs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String kw = (i % 2 == 0) ? "HV97" + String.format("%04d", 1000 + i * 317) : "097000" + String.format("%04d", 500 + i * 211);
            long t0 = System.nanoTime();
            mvc.perform(get("/api/v1/members").param("keyword", kw)
                            .with(fx.bearer(receptionistUserId, UserRole.RECEPTIONIST)))
                    .andExpect(status().isOk());
            memberSearchMs.add((System.nanoTime() - t0) / 1_000_000L);
        }

        // 2. NF1: Tra cứu hội viên tại quầy check-in (10.000 bản ghi)
        List<Long> checkinSearchMs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String kw = "HV97" + String.format("%04d", 2000 + i * 199);
            long t0 = System.nanoTime();
            mvc.perform(get("/api/v1/checkins/search-member").param("keyword", kw)
                            .with(fx.bearer(receptionistUserId, UserRole.RECEPTIONIST)))
                    .andExpect(status().isOk());
            checkinSearchMs.add((System.nanoTime() - t0) / 1_000_000L);
        }

        // 3. NF1: Check-in thủ công (20 lượt liên tiếp trên nền 10.000 hội viên)
        List<Long> manualCheckinMs = new ArrayList<>();
        for (Long mId : checkinMemberIds) {
            long t0 = System.nanoTime();
            mvc.perform(post("/api/v1/checkins")
                            .with(fx.bearer(receptionistUserId, UserRole.RECEPTIONIST))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"memberId\":" + mId + "}"))
                    .andExpect(status().isCreated());
            manualCheckinMs.add((System.nanoTime() - t0) / 1_000_000L);
        }

        // 4. NF1 (F17 T049): Danh sách nhật ký 31 ngày trên 100.000 dòng audit_logs
        List<Long> auditLogMs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            long t0 = System.nanoTime();
            mvc.perform(get("/api/v1/audit-logs")
                            .param("fromDate", "2026-11-12")
                            .param("toDate", "2026-12-12")
                            .param("page", String.valueOf(i % 5))
                            .param("size", "20")
                            .with(fx.bearer(ownerUserId, UserRole.SUPER_ADMIN)))
                    .andExpect(status().isOk());
            auditLogMs.add((System.nanoTime() - t0) / 1_000_000L);
        }

        // 5. NF1 (F19 T044): API thành tích & bảng xếp hạng trên 10.000 hội viên
        List<Long> achievementsMs = new ArrayList<>();
        List<Long> leaderboardMs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            long t0 = System.nanoTime();
            mvc.perform(get("/api/v1/me/achievements")
                            .with(fx.bearer(memberUserId, UserRole.MEMBER)))
                    .andExpect(status().isOk());
            achievementsMs.add((System.nanoTime() - t0) / 1_000_000L);

            long t1 = System.nanoTime();
            mvc.perform(get("/api/v1/me/leaderboard")
                            .with(fx.bearer(memberUserId, UserRole.MEMBER)))
                    .andExpect(status().isOk());
            leaderboardMs.add((System.nanoTime() - t1) / 1_000_000L);
        }

        // 6. NF3: 100 người dùng đồng thời
        int concurrentUsers = 100;
        CountDownLatch ready = new CountDownLatch(concurrentUsers);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(concurrentUsers);
        List<Long> concurrentMs = new ArrayList<>(concurrentUsers);
        long batchStart;
        long batchWallMs;
        try {
            List<Future<Long>> futures = new ArrayList<>(concurrentUsers);
            for (int i = 0; i < concurrentUsers; i++) {
                final int idx = i;
                Callable<Long> task = () -> {
                    ready.countDown();
                    start.await();
                    long t0 = System.nanoTime();
                    int code = switch (idx % 4) {
                        case 0 -> mvc.perform(get("/api/v1/members")
                                        .param("keyword", "HV97" + String.format("%04d", 1000 + idx * 37))
                                        .with(fx.bearer(receptionistUserId, UserRole.RECEPTIONIST)))
                                .andReturn().getResponse().getStatus();
                        case 1 -> mvc.perform(get("/api/v1/audit-logs")
                                        .param("fromDate", "2026-11-12")
                                        .param("toDate", "2026-12-12")
                                        .param("size", "20")
                                        .with(fx.bearer(ownerUserId, UserRole.SUPER_ADMIN)))
                                .andReturn().getResponse().getStatus();
                        case 2 -> mvc.perform(get("/api/v1/me/achievements")
                                        .with(fx.bearer(memberUserId, UserRole.MEMBER)))
                                .andReturn().getResponse().getStatus();
                        default -> mvc.perform(get("/api/v1/me/leaderboard")
                                        .with(fx.bearer(memberUserId, UserRole.MEMBER)))
                                .andReturn().getResponse().getStatus();
                    };
                    long elapsed = (System.nanoTime() - t0) / 1_000_000L;
                    assertThat(code).isEqualTo(200);
                    return elapsed;
                };
                futures.add(pool.submit(task));
            }
            ready.await();
            batchStart = System.nanoTime();
            start.countDown();
            for (Future<Long> f : futures) {
                concurrentMs.add(f.get());
            }
            batchWallMs = (System.nanoTime() - batchStart) / 1_000_000L;
        } finally {
            pool.shutdownNow();
        }

        // In bảng kết quả chi tiết ra log CI để đối chiếu trực tiếp
        System.out.println("=== [S3-53 NF1/NF3 BENCHMARK SUMMARY] ===");
        System.out.printf("ENV: OS=%s %s | Java=%s | CPUs=%d | MaxHeap=%dMB | Members=%d | AuditLogs=%d%n",
                System.getProperty("os.name"), System.getProperty("os.arch"),
                System.getProperty("java.version"), Runtime.getRuntime().availableProcessors(),
                Runtime.getRuntime().maxMemory() / (1024 * 1024), memberCount, auditCount);
        printStats("NF1_MEMBER_SEARCH_10K", memberSearchMs);
        printStats("NF1_CHECKIN_SEARCH_10K", checkinSearchMs);
        printStats("NF1_MANUAL_CHECKIN_10K", manualCheckinMs);
        printStats("NF1_AUDIT_LOGS_100K_31D", auditLogMs);
        printStats("NF1_F19_ACHIEVEMENTS_10K", achievementsMs);
        printStats("NF1_F19_LEADERBOARD_10K", leaderboardMs);
        printStats("NF3_CONCURRENT_100_USERS", concurrentMs);
        System.out.printf("NF3_CONCURRENT_100_WALL_MS=%d%n", batchWallMs);
        System.out.println("=== [END S3-53 BENCHMARK] ===");

        assertThat(percentile(memberSearchMs, 95)).isLessThan(NF1_LIMIT_MS);
        assertThat(percentile(checkinSearchMs, 95)).isLessThan(NF1_LIMIT_MS);
        assertThat(percentile(manualCheckinMs, 95)).isLessThan(NF1_LIMIT_MS);
        assertThat(percentile(auditLogMs, 95)).isLessThan(NF1_LIMIT_MS);
        assertThat(percentile(achievementsMs, 95)).isLessThan(NF1_LIMIT_MS);
        assertThat(percentile(leaderboardMs, 95)).isLessThan(NF1_LIMIT_MS);
        assertThat(concurrentMs).hasSize(concurrentUsers);
    }

    private static void printStats(String name, List<Long> values) {
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        long p50 = percentile(sorted, 50);
        long p95 = percentile(sorted, 95);
        long max = sorted.get(sorted.size() - 1);
        double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0);
        System.out.printf("METRIC %s | n=%d | avg=%.1fms | p50=%dms | p95=%dms | max=%dms%n",
                name, sorted.size(), avg, p50, p95, max);
    }

    private static long percentile(List<Long> values, int p) {
        List<Long> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int idx = (int) Math.ceil((p / 100.0) * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(idx, sorted.size() - 1)));
    }
}
