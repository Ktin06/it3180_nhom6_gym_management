package vn.edu.hust.nhom6.gym.feature.hr;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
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
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.auth.service.JwtTokenService;
import vn.edu.hust.nhom6.gym.feature.hr.HrFixtures.StaffAccount;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, MutableClockConfiguration.class})
class MyShiftIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    @Autowired
    MutableClock clock;

    HrFixtures fx;
    Long owner;
    Long memberUser;
    StaffAccount ql1;
    StaffAccount lt1;
    StaffAccount hlv1;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 15, 0));
        fx = new HrFixtures(jdbc, tokens);
        fx.reset();
        owner = fx.owner("owner@gym.vn");
        memberUser = fx.memberUser("member@gym.vn");
        ql1 = fx.staff("ql1@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "QL01", "Quản lý 1", "0901111111", 12_000_000, null, "ACTIVE");
        lt1 = fx.staff("lt1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT01", "Lễ tân 1", "0902222222", 6_000_000, null, "ACTIVE");
        hlv1 = fx.staff("hlv1@gym.vn", UserRole.TRAINER, fx.cn01, "HLV01", "HLV 1", "0903333333", 8_000_000, null, "ACTIVE");
    }

    @Test
    @DisplayName("TC-F13.3.1-01a: Chỉ trả ca của nhân viên đang đăng nhập, ẩn ca đã bỏ và bỏ qua staffId")
    void returnsOnlyOwnNonDeletedShifts() throws Exception {
        Long ownShift = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T00:00:00Z"),
                OffsetDateTime.parse("2026-12-05T04:00:00Z"),
                ql1.userId());
        Long deletedOwn = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T00:00:00Z"),
                OffsetDateTime.parse("2026-12-06T04:00:00Z"),
                ql1.userId());
        jdbc.update("UPDATE shifts SET deleted_at = NOW() WHERE id = ?", deletedOwn);
        fx.shift(
                hlv1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T01:00:00Z"),
                OffsetDateTime.parse("2026-12-05T05:00:00Z"),
                ql1.userId());

        mvc.perform(get("/api/v1/hr/my-shifts")
                        .param("from", "2026-12-05")
                        .param("to", "2026-12-07")
                        .param("staffId", String.valueOf(hlv1.staffId()))
                        .with(fx.bearer(lt1.userId(), UserRole.RECEPTIONIST)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts.length()").value(1))
                .andExpect(jsonPath("$.shifts[0].id").value(ownShift));

        mvc.perform(get("/api/v1/me/shifts")
                        .param("from", "2026-12-05")
                        .param("to", "2026-12-07")
                        .with(fx.bearer(lt1.userId(), UserRole.RECEPTIONIST)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts.length()").value(1));
    }

    @Test
    @DisplayName("TC-F13.3.1-02b: Hiển thị đủ các trạng thái chấm công qua API ca của tôi")
    void displaysAttendanceStatuses() throws Exception {
        Long sOnTime = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T00:00:00Z"),
                OffsetDateTime.parse("2026-12-05T02:00:00Z"),
                ql1.userId());
        Long sLate = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T02:00:00Z"),
                OffsetDateTime.parse("2026-12-05T04:00:00Z"),
                ql1.userId());
        Long sEarly = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T04:00:00Z"),
                OffsetDateTime.parse("2026-12-05T06:00:00Z"),
                ql1.userId());
        Long sAbsent = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T06:00:00Z"),
                OffsetDateTime.parse("2026-12-05T07:30:00Z"),
                ql1.userId());
        Long sFuture = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-06T00:00:00Z"),
                OffsetDateTime.parse("2026-12-06T04:00:00Z"),
                ql1.userId());

        jdbc.update(
                "INSERT INTO attendances (staff_id, shift_id, status, check_in_at) VALUES (?, ?, 'LATE', ?)",
                lt1.staffId(), sLate, OffsetDateTime.parse("2026-12-05T02:20:00Z"));
        jdbc.update(
                "INSERT INTO attendances (staff_id, shift_id, status, check_out_at) VALUES (?, ?, 'EARLY_LEAVE', ?)",
                lt1.staffId(), sEarly, OffsetDateTime.parse("2026-12-05T05:30:00Z"));
        jdbc.update(
                "INSERT INTO attendances (staff_id, shift_id, status) VALUES (?, ?, 'ABSENT')",
                lt1.staffId(), sAbsent);

        mvc.perform(get("/api/v1/hr/my-shifts")
                        .param("from", "2026-12-05")
                        .param("to", "2026-12-06")
                        .with(fx.bearer(lt1.userId(), UserRole.RECEPTIONIST)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts.length()").value(5))
                .andExpect(jsonPath("$.shifts[0].id").value(sOnTime))
                .andExpect(jsonPath("$.shifts[0].attendance.status").value("ON_TIME"))
                .andExpect(jsonPath("$.shifts[1].attendance.status").value("LATE"))
                .andExpect(jsonPath("$.shifts[2].attendance.status").value("EARLY_LEAVE"))
                .andExpect(jsonPath("$.shifts[3].attendance.status").value("ABSENT"))
                .andExpect(jsonPath("$.shifts[4].id").value(sFuture))
                .andExpect(jsonPath("$.shifts[4].attendance.status").value("NOT_STARTED"));
    }

    @Test
    @DisplayName("TC-F13.3.1-03a: Chủ chuỗi và hội viên gọi API ca của tôi bị 403")
    void rejectsOwnerAndMember() throws Exception {
        mvc.perform(get("/api/v1/hr/my-shifts")
                        .param("from", "2026-12-07")
                        .param("to", "2026-12-13")
                        .with(fx.bearer(owner, UserRole.SUPER_ADMIN)))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/hr/my-shifts")
                        .param("from", "2026-12-07")
                        .param("to", "2026-12-13")
                        .with(fx.bearer(memberUser, UserRole.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-F13.3.1-04a: Khoảng ngày quá 31 ngày hoặc ngược ngày trả 422")
    void rejectsInvalidDateRange() throws Exception {
        mvc.perform(get("/api/v1/hr/my-shifts")
                        .param("from", "2026-12-01")
                        .param("to", "2027-01-01")
                        .with(fx.bearer(lt1.userId(), UserRole.RECEPTIONIST)))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(get("/api/v1/hr/my-shifts")
                        .param("from", "2026-12-10")
                        .param("to", "2026-12-05")
                        .with(fx.bearer(lt1.userId(), UserRole.RECEPTIONIST)))
                .andExpect(status().isUnprocessableEntity());
    }
}
