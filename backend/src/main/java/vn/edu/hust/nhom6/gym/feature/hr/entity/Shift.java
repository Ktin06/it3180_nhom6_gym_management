package vn.edu.hust.nhom6.gym.feature.hr.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Ca làm việc của nhân viên (bảng {@code shifts}, V7_02 + V9_09, F13 UC-F13.1 đến UC-F13.3).
 *
 * <p>Không xóa cứng: bỏ ca chưa bắt đầu đặt {@code deleted_at} (BR-F13-04).
 */
@Entity
@Table(name = "shifts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shift extends BaseEntity {

    @Column(name = "staff_id", nullable = false)
    private Long staffId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "start_at", nullable = false)
    private OffsetDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private OffsetDateTime endAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    public static Shift create(Long staffId, Long branchId, OffsetDateTime startAt, OffsetDateTime endAt,
            Long createdBy) {
        Shift shift = new Shift();
        shift.staffId = staffId;
        shift.branchId = branchId;
        shift.startAt = startAt;
        shift.endAt = endAt;
        shift.createdBy = createdBy;
        return shift;
    }

    public void reschedule(Long staffId, Long branchId, OffsetDateTime startAt, OffsetDateTime endAt) {
        this.staffId = staffId;
        this.branchId = branchId;
        this.startAt = startAt;
        this.endAt = endAt;
    }

    public void softDelete(OffsetDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
