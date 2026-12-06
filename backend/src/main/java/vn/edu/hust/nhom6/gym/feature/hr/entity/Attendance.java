package vn.edu.hust.nhom6.gym.feature.hr.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Ngoại lệ chấm công theo ca làm (bảng {@code attendances}, V7_03, F13 UC-F13.2).
 *
 * <p>Mỗi ca có tối đa một dòng ({@code uq_attendances_shift}); ca chưa có dòng sau khi bắt đầu mặc định là
 * {@link AttendanceStatus#ON_TIME} (BR-F13-05). Khi đặt lại {@code ON_TIME}, giữ nguyên dòng để không xóa dữ liệu.
 */
@Entity
@Table(name = "attendances")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Attendance extends BaseEntity {

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "shift_id", nullable = false, unique = true)
    private Long shiftId;

    @Column(name = "check_in_at")
    private OffsetDateTime checkInAt;

    @Column(name = "check_out_at")
    private OffsetDateTime checkOutAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AttendanceStatus status;

    public static Attendance create(Long staffId, Long shiftId, AttendanceStatus status,
            OffsetDateTime checkInAt, OffsetDateTime checkOutAt) {
        Attendance attendance = new Attendance();
        attendance.staffId = staffId;
        attendance.shiftId = shiftId;
        attendance.status = status;
        attendance.checkInAt = checkInAt;
        attendance.checkOutAt = checkOutAt;
        return attendance;
    }

    public void update(AttendanceStatus status, OffsetDateTime checkInAt, OffsetDateTime checkOutAt) {
        this.status = status;
        this.checkInAt = checkInAt;
        this.checkOutAt = checkOutAt;
    }
}
