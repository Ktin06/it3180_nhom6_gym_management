package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Attendance;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Shift;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository.StaffRow;

/** Đối tượng ca làm dùng chung cho API 1–6 (F13 T009, contracts "Đối tượng ca"). */
public record ShiftDto(
        Long id,
        Long staffId,
        String staffCode,
        String staffName,
        UserRole role,
        LocalDate date,
        String startTime,
        String endTime,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        AttendanceDto attendance,
        boolean started) {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public static ShiftDto of(Shift shift, StaffRow staff, Attendance attendance, OffsetDateTime now) {
        ZonedDateTime startVn = shift.getStartAt().atZoneSameInstant(VnTime.ZONE);
        ZonedDateTime endVn = shift.getEndAt().atZoneSameInstant(VnTime.ZONE);
        boolean started = !now.toInstant().isBefore(shift.getStartAt().toInstant());
        return new ShiftDto(
            shift.getId(),
            shift.getStaffId(),
            staff.staffCode(),
            staff.fullName(),
            staff.role(),
            startVn.toLocalDate(),
            startVn.toLocalTime().format(TIME_FMT),
            endVn.toLocalTime().format(TIME_FMT),
            shift.getStartAt().withOffsetSameInstant(ZoneOffset.UTC),
            shift.getEndAt().withOffsetSameInstant(ZoneOffset.UTC),
            AttendanceDto.resolve(shift, attendance, now),
            started);
    }
}
