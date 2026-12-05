package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.http.MediaType;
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
class AttendanceServiceIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtTokenService tokens;

    @Autowired
    MutableClock clock;

    HrFixtures fx;
    StaffAccount ql1;
    StaffAccount lt1;
    StaffAccount lt2;
    StaffAccount ltCn2;
    Long shiftPast;
    Long shiftRunning;
    Long shiftFuture;
    Long shiftCn2;

    @BeforeEach
    void setUp() {
        clock.setVn(LocalDateTime.of(2026, 12, 5, 10, 0));
        fx = new HrFixtures(jdbc, tokens);
        fx.reset();
        ql1 = fx.staff("ql1@gym.vn", UserRole.BRANCH_MANAGER, fx.cn01, "QL01", "Quản lý 1", "0901111111", 12_000_000, null, "ACTIVE");
        lt1 = fx.staff("lt1@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT01", "Lễ tân 1", "0902222222", 6_000_000, null, "ACTIVE");
        lt2 = fx.staff("lt2@gym.vn", UserRole.RECEPTIONIST, fx.cn01, "LT02", "Lễ tân 2", "0903333333", 6_000_000, null, "ACTIVE");
        ltCn2 = fx.staff("ltcn2@gym.vn", UserRole.RECEPTIONIST, fx.cn02, "LT03", "Lễ tân CN2", "0904444444", 6_000_000, null, "ACTIVE");

        // Ca đã qua: 05/12/2026 06:00-14:00 (2026-12-04T23:00Z .. 2026-12-05T07:00Z), đang diễn ra lúc 10:00 VN
        shiftPast = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-04T23:00:00Z"),
                OffsetDateTime.parse("2026-12-05T07:00:00Z"),
                ql1.userId());
        shiftRunning = fx.shift(
                lt2.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T01:00:00Z"),
                OffsetDateTime.parse("2026-12-05T05:00:00Z"),
                ql1.userId());
        shiftFuture = fx.shift(
                lt1.staffId(),
                fx.cn01,
                OffsetDateTime.parse("2026-12-05T07:00:00Z"),
                OffsetDateTime.parse("2026-12-05T11:00:00Z"),
                ql1.userId());
        shiftCn2 = fx.shift(
                ltCn2.staffId(),
                fx.cn02,
                OffsetDateTime.parse("2026-12-04T23:00:00Z"),
                OffsetDateTime.parse("2026-12-05T07:00:00Z"),
                ql1.userId());
    }

    @Test
    @DisplayName("TC-F13.2.1-02a: Chấm công ABSENT tạo đúng một dòng trong attendances")
    void recordAbsentCreatesSingleRow() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance.status").value("ABSENT"));

        assertThat(fx.count("attendances")).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F13.2.1-03a: Chấm công LATE 06:25 lưu đúng giờ UTC")
    void recordLateStoresUtcTimestamp() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE", "checkInTime": "06:25"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance.status").value("LATE"))
                .andExpect(jsonPath("$.attendance.checkInAt").value("2026-12-04T23:25:00Z"));
    }

    @Test
    @DisplayName("TC-F13.2.1-04a: Chấm công LATE thiếu giờ vào hoặc chạm biên 06:00, 14:00 trả 422")
    void rejectsInvalidLateCheckInTime() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE"}
                                """))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE", "checkInTime": "06:00"}
                                """))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE", "checkInTime": "14:00"}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.2.1-05a: Chấm công EARLY_LEAVE 12:30 hợp lệ; chạm biên 06:00, 14:00 trả 422")
    void recordEarlyLeaveAndRejectsBoundaryTimes() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "EARLY_LEAVE", "checkOutTime": "12:30"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance.status").value("EARLY_LEAVE"))
                .andExpect(jsonPath("$.attendance.checkOutAt").value("2026-12-05T05:30:00Z"));

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "EARLY_LEAVE", "checkOutTime": "06:00"}
                                """))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "EARLY_LEAVE", "checkOutTime": "14:00"}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.2.1-06a: Sửa lại chấm công cập nhật trên cùng một dòng")
    void updateAttendanceKeepsSingleRow() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE", "checkInTime": "06:15"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance.status").value("LATE"));

        assertThat(fx.count("attendances")).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F13.2.1-07a: Đặt lại ON_TIME xóa giờ vào/ra và giữ nguyên một dòng")
    void resetOnTimeClearsCheckTimes() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE", "checkInTime": "06:15"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ON_TIME"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance.status").value("ON_TIME"))
                .andExpect(jsonPath("$.attendance.checkInAt").isEmpty())
                .andExpect(jsonPath("$.attendance.checkOutAt").isEmpty());

        assertThat(fx.count("attendances")).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-F13.2.1-08a: Chấm công ca chưa bắt đầu trả 422")
    void cannotRecordFutureShift() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftFuture)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("TC-F13.2.1-09a: Ca đang diễn ra được ghi nhận chấm công 200")
    void canRecordOngoingShift() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftRunning)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "LATE", "checkInTime": "08:20"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendance.status").value("LATE"));
    }

    @Test
    @DisplayName("TC-F13.2.1-10a: Bảng lương tháng của nhân viên đã chốt trả 422, nhân viên khác vẫn chấm được")
    void confirmedPayrollBlocksOnlyThatStaff() throws Exception {
        jdbc.update("""
                INSERT INTO payrolls (staff_id, branch_id, month, total_shifts, absent_shifts,
                    base_amount, commission_amount, deduction, total, status)
                VALUES (?, ?, '2026-12', 1, 0, 6000000, 0, 0, 6000000, 'CONFIRMED')""",
                lt1.staffId(), fx.cn01);

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftRunning)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-F13.2.1-11a: Chấm công ca chi nhánh khác trả 403 và ca đã bỏ trả 404")
    void crossBranchIs403AndDeletedIs404() throws Exception {
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftCn2)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isForbidden());

        jdbc.update("UPDATE shifts SET deleted_at = NOW() WHERE id = ?", shiftPast);
        mvc.perform(put("/api/v1/hr/shifts/{id}/attendance", shiftPast)
                        .with(fx.bearer(ql1.userId(), UserRole.BRANCH_MANAGER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "ABSENT"}
                                """))
                .andExpect(status().isNotFound());
    }
}
