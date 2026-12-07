package vn.edu.hust.nhom6.gym.feature.membershipchange.entity;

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
 * Yêu cầu chuyển nhượng gói tập (bảng {@code membership_transfers}, F15).
 */
@Entity
@Table(name = "membership_transfers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MembershipTransfer extends BaseEntity {

    @Column(name = "from_membership_id", nullable = false)
    private Long fromMembershipId;

    @Column(name = "to_membership_id")
    private Long toMembershipId;

    @Column(name = "from_member_id", nullable = false)
    private Long fromMemberId;

    @Column(name = "to_member_id", nullable = false)
    private Long toMemberId;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(nullable = false)
    private Integer fee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransferStatus status;

    @Column(name = "approved_by")
    private Long approvedBy;

    public static MembershipTransfer create(Long fromMembershipId, Long fromMemberId, Long toMemberId,
            Long invoiceId, int fee, Long approvedBy) {
        MembershipTransfer t = new MembershipTransfer();
        t.fromMembershipId = fromMembershipId;
        t.fromMemberId = fromMemberId;
        t.toMemberId = toMemberId;
        t.invoiceId = invoiceId;
        t.fee = fee;
        t.status = TransferStatus.PENDING;
        t.approvedBy = approvedBy;
        return t;
    }

    public void complete(Long toMembershipId) {
        requirePending();
        if (toMembershipId == null || toMembershipId <= 0) {
            throw new IllegalArgumentException("toMembershipId phải hợp lệ khi hoàn tất chuyển nhượng.");
        }
        this.toMembershipId = toMembershipId;
        this.status = TransferStatus.COMPLETED;
    }

    public void cancel() {
        requirePending();
        this.status = TransferStatus.CANCELLED;
    }

    private void requirePending() {
        if (this.status != TransferStatus.PENDING) {
            throw new IllegalStateException("Chuyển nhượng " + getId() + " đang " + status + ", cần PENDING");
        }
    }
}
