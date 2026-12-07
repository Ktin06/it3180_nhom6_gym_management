package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.hr.dto.AttendanceDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftAttendanceStatus;
import vn.edu.hust.nhom6.gym.feature.hr.dto.ShiftDto;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Attendance;
import vn.edu.hust.nhom6.gym.feature.hr.entity.AttendanceStatus;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Shift;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository.StaffRow;

class ShiftDtoTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 5);
    private static final VnTime VN_TIME = new VnTime(Clock.system(VnTime.ZONE));
    private static final StaffRow STAFF = new StaffRow(
            10L, 100L, 1L, "NV0010", "Nguyễn Văn A", "0901234567",
            UserRole.RECEPTIONIST, 6_000_000, null, "ACTIVE");

    @Test
    @DisplayName("TC-F13.2.1-01a: Ca chưa bắt đầu và đã qua không có bản ghi chấm công trả UNMARKED và ON_TIME")
    void unmarkedAndImplicitOnTime() {
        OffsetDateTime start = VN_TIME.at(DAY, LocalTime.of(14, 0));
        OffsetDateTime end = VN_TIME.at(DAY, LocalTime.of(18, 0));
        Shift shift = Shift.create(10L, 1L, start, end, 1L);

        OffsetDateTime beforeStart = VN_TIME.at(DAY, LocalTime.of(8, 0));
        ShiftDto futureDto = ShiftDto.of(shift, STAFF, null, beforeStart);
        assertThat(futureDto.started()).isFalse();
        assertThat(futureDto.attendance().status()).isEqualTo(ShiftAttendanceStatus.NOT_STARTED);

        OffsetDateTime afterStart = VN_TIME.at(DAY, LocalTime.of(15, 0));
        ShiftDto startedDto = ShiftDto.of(shift, STAFF, null, afterStart);
        assertThat(startedDto.started()).isTrue();
        assertThat(startedDto.attendance().status()).isEqualTo(ShiftAttendanceStatus.ON_TIME);
    }

    @Test
    @DisplayName("TC-F13.3.1-02a: Ánh xạ đủ bốn trạng thái chấm công với giờ Việt Nam")
    void mapsAllAttendanceStatuses() {
        OffsetDateTime start = VN_TIME.at(DAY, LocalTime.of(6, 0));
        OffsetDateTime end = VN_TIME.at(DAY, LocalTime.of(14, 0));
        Shift shift = Shift.create(10L, 1L, start, end, 1L);
        OffsetDateTime now = VN_TIME.at(DAY, LocalTime.of(15, 0));

        Attendance absent = Attendance.create(10L, 1L, AttendanceStatus.ABSENT, null, null);
        assertThat(AttendanceDto.resolve(shift, absent, now).status())
                .isEqualTo(ShiftAttendanceStatus.ABSENT);

        Attendance late = Attendance.create(
                10L, 1L, AttendanceStatus.LATE, VN_TIME.at(DAY, LocalTime.of(6, 25)), null);
        AttendanceDto lateDto = AttendanceDto.resolve(shift, late, now);
        assertThat(lateDto.status()).isEqualTo(ShiftAttendanceStatus.LATE);
        assertThat(lateDto.checkInAt()).isEqualTo(OffsetDateTime.parse("2026-12-04T23:25:00Z"));
        assertThat(lateDto.checkOutAt()).isNull();

        Attendance early = Attendance.create(
                10L, 1L, AttendanceStatus.EARLY_LEAVE, null, VN_TIME.at(DAY, LocalTime.of(12, 30)));
        AttendanceDto earlyDto = AttendanceDto.resolve(shift, early, now);
        assertThat(earlyDto.status()).isEqualTo(ShiftAttendanceStatus.EARLY_LEAVE);
        assertThat(earlyDto.checkInAt()).isNull();
        assertThat(earlyDto.checkOutAt()).isEqualTo(OffsetDateTime.parse("2026-12-05T05:30:00Z"));

        Attendance onTime = Attendance.create(10L, 1L, AttendanceStatus.ON_TIME, null, null);
        assertThat(AttendanceDto.resolve(shift, onTime, now).status())
                .isEqualTo(ShiftAttendanceStatus.ON_TIME);

        StaffRow trainer = new StaffRow(
                11L, 101L, 1L, "HLV01", "Trần B", "0902223334",
                UserRole.TRAINER, 8_000_000, new BigDecimal("0.1500"), "ACTIVE");
        ShiftDto dto = ShiftDto.of(shift, trainer, late, now);
        assertThat(dto.date()).isEqualTo(DAY);
        assertThat(dto.startTime()).isEqualTo("06:00");
        assertThat(dto.endTime()).isEqualTo("14:00");
        assertThat(dto.role()).isEqualTo(UserRole.TRAINER);
    }
}
