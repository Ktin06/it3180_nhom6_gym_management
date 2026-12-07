package vn.edu.hust.nhom6.gym.feature.membershipchange.entity;

import java.time.LocalDate;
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
 * Yêu cầu bảo lưu gói tập (bảng {@code membership_freezes}, F15).
 */
@Entity
@Table(name = "membership_freezes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MembershipFreeze extends BaseEntity {

    @Column(name = "membership_id", nullable = false)
    private Long membershipId;

    @Column(name = "requested_by", nullable = false)
    private Long requestedBy;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(columnDefinition = "text")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FreezeStatus status;

    @Column(name = "decided_at")
    private OffsetDateTime decidedAt;

    public static MembershipFreeze create(Long membershipId, Long requestedBy, LocalDate fromDate, LocalDate toDate,
            String reason) {
        MembershipFreeze f = new MembershipFreeze();
        f.membershipId = membershipId;
        f.requestedBy = requestedBy;
        f.fromDate = fromDate;
        f.toDate = toDate;
        f.reason = reason;
        f.status = FreezeStatus.PENDING;
        return f;
    }

    public int days() {
        return (int) (toDate.toEpochDay() - fromDate.toEpochDay() + 1);
    }

    public void approve(Long actorId, OffsetDateTime now) {
        requireStatus(FreezeStatus.PENDING);
        this.status = FreezeStatus.APPROVED;
        this.approvedBy = actorId;
        this.decidedAt = now;
    }

    public void reject(Long actorId, OffsetDateTime now) {
        requireStatus(FreezeStatus.PENDING);
        this.status = FreezeStatus.REJECTED;
        this.approvedBy = actorId;
        this.decidedAt = now;
    }

    public void cancelPending(Long actorId, OffsetDateTime now) {
        requireStatus(FreezeStatus.PENDING);
        this.status = FreezeStatus.CANCELLED;
        this.approvedBy = actorId;
        this.decidedAt = now;
    }

    /** Kết thúc bảo lưu APPROVED trước ngày bắt đầu hoặc đúng ngày bắt đầu (to_date giữ nguyên). */
    public void cancelApprovedBeforeOrOnStart(Long actorId, OffsetDateTime now) {
        requireStatus(FreezeStatus.APPROVED);
        this.status = FreezeStatus.CANCELLED;
        this.approvedBy = actorId;
        this.decidedAt = now;
    }

    /** Kết thúc bảo lưu APPROVED khi đang giữa kỳ (from_date < today <= to_date): thu gọn to_date về hôm qua. */
    public void shortenTo(LocalDate newToDate, Long actorId, OffsetDateTime now) {
        requireStatus(FreezeStatus.APPROVED);
        if (newToDate.isBefore(fromDate)) {
            throw new IllegalArgumentException("Ngày kết thúc mới không được trước ngày bắt đầu bảo lưu.");
        }
        this.toDate = newToDate;
        this.approvedBy = actorId;
        this.decidedAt = now;
    }

    private void requireStatus(FreezeStatus expected) {
        if (this.status != expected) {
            throw new IllegalStateException("Yêu cầu bảo lưu " + getId() + " đang " + status + ", cần " + expected);
        }
    }
}
