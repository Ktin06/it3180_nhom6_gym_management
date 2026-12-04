package vn.edu.hust.nhom6.gym.feature.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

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
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.invoice.SaleFixtures;

/**
 * Kiểm thử tích hợp {@code GET /api/v1/branches/{id}/open-items} (F18 T020, AC-F18.3.1-01, BR-F18-02, data-model.md mục 3).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class BranchOpenItemsIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired MutableClock clock;

    SaleFixtures sale;
    Long owner;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        sale = new SaleFixtures(jdbc, tokens);
        sale.reset();
        jdbc.execute("""
            TRUNCATE TABLE pt_sessions, class_bookings, class_sessions, class_schedules, rooms, class_types
            RESTART IDENTITY CASCADE""");
        jdbc.update("UPDATE branches SET status = 'ACTIVE' WHERE code IN ('CN01', 'CN02')");
        owner = sale.staff("cc.oi@example.com", UserRole.SUPER_ADMIN, null);
    }

    private static OffsetDateTime vn(LocalDateTime dt) {
        return dt.atZone(VnTime.ZONE).toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC);
    }

    @Test
    @DisplayName("TC-F18.3.1-01a: đếm đúng 5 con số việc dở; không đếm gói toàn chuỗi, buổi lớp đã qua hoặc không có chỗ BOOKED, không đổi trạng thái chi nhánh")
    void countsFiveOpenItemsAccurately() throws Exception {
        Long cn02 = sale.cn02;
        // 3 nhân viên ACTIVE + 1 nhân viên có user DISABLED (không đếm)
        Long staff1 = sale.staff("ql.cn02.oi@example.com", UserRole.BRANCH_MANAGER, cn02);
        sale.staff("lt.cn02.oi@example.com", UserRole.RECEPTIONIST, cn02);
        Long ptUser = sale.staff("pt.cn02.oi@example.com", UserRole.TRAINER, cn02);
        Long ptStaffId = jdbc.queryForObject("SELECT id FROM staff WHERE user_id = ?", Long.class, ptUser);
        Long disabledStaff = sale.staff("off.cn02.oi@example.com", UserRole.RECEPTIONIST, cn02);
        jdbc.update("UPDATE users SET status = 'DISABLED' WHERE id = ?", disabledStaff);

        // 2 gói riêng ACTIVE + 1 gói riêng PENDING (= 3); 1 gói riêng EXPIRED + 1 gói toàn chuỗi ACTIVE (không đếm)
        Long m1 = sale.member("HV818301", "0988180301", cn02, "ACTIVE");
        Long m2 = sale.member("HV818302", "0988180302", cn02, "ACTIVE");
        Long m3 = sale.member("HV818303", "0988180303", cn02, "ACTIVE");
        Long m4 = sale.member("HV818304", "0988180304", cn02, "ACTIVE");
        Long localPkg = sale.pkg("OI_L", "TIME", null, 500_000, cn02, "ACTIVE");
        Long chainPkg = sale.pkg("OI_C", "TIME", null, 900_000, null, "ACTIVE");
        sale.membership(m1, localPkg, "TIME", cn02, "ACTIVE", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);
        sale.membership(m2, localPkg, "TIME", cn02, "ACTIVE", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);
        sale.membership(m3, localPkg, "TIME", cn02, "PENDING", LocalDate.of(2026, 12, 5), LocalDate.of(2027, 1, 3), null);
        sale.membership(m4, localPkg, "TIME", cn02, "EXPIRED", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 30), null);
        sale.membership(m1, chainPkg, "TIME", null, "ACTIVE", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), null);

        // 1 buổi lớp ngày mai có 4 chỗ BOOKED (đếm 1 buổi); 1 buổi lớp đã qua có BOOKED (không đếm);
        // 1 buổi lớp ngày mai chỉ có chỗ CANCELLED (không đếm); 1 buổi lớp ngày mai CANCELLED (không đếm)
        Long roomId = jdbc.queryForObject(
            "INSERT INTO rooms (branch_id, name, capacity) VALUES (?, 'Studio CN2', 20) RETURNING id", Long.class, cn02);
        Long typeId = jdbc.queryForObject(
            "INSERT INTO class_types (name) VALUES ('Yoga CN2') RETURNING id", Long.class);
        Long schedId = jdbc.queryForObject("""
            INSERT INTO class_schedules (branch_id, class_type_id, trainer_id, room_id, day_of_week,
                                         start_time, end_time, capacity, valid_from, status)
            VALUES (?, ?, ?, ?, 7, '09:00', '10:00', 20, '2026-12-01', 'ACTIVE') RETURNING id""",
            Long.class, cn02, typeId, ptStaffId, roomId);

        Long tomorrowWith4 = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, class_type_id, branch_id, trainer_id, room_id, occurrence_date,
                                        start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, '2026-12-06', ?, ?, 20, 'SCHEDULED') RETURNING id""",
            Long.class, schedId, typeId, cn02, ptStaffId, roomId,
            vn(LocalDateTime.of(2026, 12, 6, 9, 0)), vn(LocalDateTime.of(2026, 12, 6, 10, 0)));
        for (Long memberId : new Long[]{m1, m2, m3, m4}) {
            jdbc.update("""
                INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at)
                VALUES (?, ?, ?, 'BOOKED', now())""", tomorrowWith4, memberId, staff1);
        }

        Long pastWithBooked = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, class_type_id, branch_id, trainer_id, room_id, occurrence_date,
                                        start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, '2026-12-04', ?, ?, 20, 'SCHEDULED') RETURNING id""",
            Long.class, schedId, typeId, cn02, ptStaffId, roomId,
            vn(LocalDateTime.of(2026, 12, 4, 9, 0)), vn(LocalDateTime.of(2026, 12, 4, 10, 0)));
        jdbc.update("""
            INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at)
            VALUES (?, ?, ?, 'BOOKED', now())""", pastWithBooked, m1, staff1);

        Long tomorrowNoBooked = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, class_type_id, branch_id, trainer_id, room_id, occurrence_date,
                                        start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, '2026-12-07', ?, ?, 20, 'SCHEDULED') RETURNING id""",
            Long.class, schedId, typeId, cn02, ptStaffId, roomId,
            vn(LocalDateTime.of(2026, 12, 7, 9, 0)), vn(LocalDateTime.of(2026, 12, 7, 10, 0)));
        jdbc.update("""
            INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at, cancelled_at, cancel_reason)
            VALUES (?, ?, ?, 'CANCELLED', now(), now(), 'BY_MEMBER')""", tomorrowNoBooked, m1, staff1);

        Long tomorrowCancelledSession = jdbc.queryForObject("""
            INSERT INTO class_sessions (class_schedule_id, class_type_id, branch_id, trainer_id, room_id, occurrence_date,
                                        start_at, end_at, capacity, status)
            VALUES (?, ?, ?, ?, ?, '2026-12-08', ?, ?, 20, 'CANCELLED') RETURNING id""",
            Long.class, schedId, typeId, cn02, ptStaffId, roomId,
            vn(LocalDateTime.of(2026, 12, 8, 9, 0)), vn(LocalDateTime.of(2026, 12, 8, 10, 0)));
        jdbc.update("""
            INSERT INTO class_bookings (class_session_id, member_id, created_by, status, booked_at)
            VALUES (?, ?, ?, 'BOOKED', now())""", tomorrowCancelledSession, m1, staff1);

        // 0 buổi PT sắp tới (1 buổi PT quá khứ BOOKED không đếm)
        Long ptPkg = sale.pkg("OI_PT", "PT", 10, 2_000_000, cn02, "ACTIVE");
        Long ptMs = sale.membership(m4, ptPkg, "PT", cn02, "EXPIRED",
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), 5);
        jdbc.update("""
            INSERT INTO pt_sessions (trainer_id, member_id, membership_id, branch_id, start_at, end_at, status)
            VALUES (?, ?, ?, ?, ?, ?, 'BOOKED')""",
            ptStaffId, m4, ptMs, cn02,
            vn(LocalDateTime.of(2026, 12, 4, 15, 0)), vn(LocalDateTime.of(2026, 12, 4, 16, 0)));

        // 1 hóa đơn PENDING + 1 hóa đơn PAID (không đếm)
        jdbc.update("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status)
            VALUES ('HDOI01', ?, ?, ?, 'COUNTER', 500000, 500000, 'PENDING')""", cn02, m3, staff1);
        jdbc.update("""
            INSERT INTO invoices (code, branch_id, member_id, created_by, source, subtotal, total, status, paid_at)
            VALUES ('HDOI02', ?, ?, ?, 'COUNTER', 500000, 500000, 'PAID', now())""", cn02, m1, staff1);

        mvc.perform(get("/api/v1/branches/{id}/open-items", cn02)
                .with(sale.bearer(owner, UserRole.SUPER_ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.branchId").value(cn02))
            .andExpect(jsonPath("$.activeStaff").value(3))
            .andExpect(jsonPath("$.openMemberships").value(3))
            .andExpect(jsonPath("$.upcomingClassSessions").value(1))
            .andExpect(jsonPath("$.upcomingPtSessions").value(0))
            .andExpect(jsonPath("$.pendingInvoices").value(1));

        String status = jdbc.queryForObject("SELECT status FROM branches WHERE id = ?", String.class, cn02);
        assertThat(status).isEqualTo("ACTIVE");
    }
}
