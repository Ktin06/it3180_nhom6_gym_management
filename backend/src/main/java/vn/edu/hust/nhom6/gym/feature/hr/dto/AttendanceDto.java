package vn.edu.hust.nhom6.gym.feature.hr.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import vn.edu.hust.nhom6.gym.feature.hr.entity.Attendance;
import vn.edu.hust.nhom6.gym.feature.hr.entity.Shift;

/**
 * Kết quả chấm công hiển thị trên từng ca làm (F13 T009, BR-F13-05, contracts "Đối tượng ca").
 *
 * <p>Ca chưa bắt đầu ({@code now < startAt}) trả {@link ShiftAttendanceStatus#NOT_STARTED}; ca đã bắt đầu mà
 * chưa có dòng {@code attendances} trả {@link ShiftAttendanceStatus#ON_TIME}.
 */
public record AttendanceDto(
        ShiftAttendanceStatus status,
        OffsetDateTime checkInAt,
        OffsetDateTime checkOutAt) {

    public static AttendanceDto resolve(Shift shift, Attendance attendance, OffsetDateTime now) {
        if (now.toInstant().isBefore(shift.getStartAt().toInstant())) {
            return new AttendanceDto(ShiftAttendanceStatus.NOT_STARTED, null, null);
        }
        if (attendance == null) {
            return new AttendanceDto(ShiftAttendanceStatus.ON_TIME, null, null);
        }
        ShiftAttendanceStatus display = ShiftAttendanceStatus.valueOf(attendance.getStatus().name());
        return new AttendanceDto(
            display,
            toUtc(attendance.getCheckInAt()),
            toUtc(attendance.getCheckOutAt()));
    }

    private static OffsetDateTime toUtc(OffsetDateTime value) {
        return value == null ? null : value.withOffsetSameInstant(ZoneOffset.UTC);
    }
}
