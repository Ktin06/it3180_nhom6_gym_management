package vn.edu.hust.nhom6.gym.feature.membershipchange.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipTransfer;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.TransferStatus;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;

public interface MembershipTransferRepository extends JpaRepository<MembershipTransfer, Long> {

    boolean existsByFromMembershipIdAndStatus(Long fromMembershipId, TransferStatus status);

    @Query("""
        SELECT COUNT(t) > 0 FROM MembershipTransfer t
        JOIN Membership m ON m.id = t.fromMembershipId
        WHERE t.toMemberId = :toMemberId
          AND t.status = 'PENDING'
          AND m.packageType = :packageType
          AND ((:branchId IS NULL AND m.branchId IS NULL) OR m.branchId = :branchId)
        """)
    boolean existsPendingToMemberWithSameTypeAndScope(
        @Param("toMemberId") Long toMemberId,
        @Param("packageType") PackageType packageType,
        @Param("branchId") Long branchId);

    Optional<MembershipTransfer> findByInvoiceId(Long invoiceId);

    record TransferRow(
        MembershipTransfer transfer,
        String fromMemberName,
        String toMemberName,
        String packageName,
        Long branchId,
        LocalDate endDate,
        Integer remainingSessions,
        String invoiceCode
    ) { }

    @Query("""
        SELECT new vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipTransferRepository$TransferRow(
            t,
            fm.fullName,
            tm.fullName,
            p.name,
            COALESCE(m.branchId, fm.homeBranchId),
            m.endDate,
            m.remainingSessions,
            inv.code
        )
        FROM MembershipTransfer t
        JOIN Membership m ON m.id = t.fromMembershipId
        JOIN Member fm ON fm.id = t.fromMemberId
        JOIN Member tm ON tm.id = t.toMemberId
        JOIN GymPackage p ON p.id = m.packageId
        LEFT JOIN Invoice inv ON inv.id = t.invoiceId
        WHERE (:status IS NULL OR t.status = :status)
          AND (:branchId IS NULL OR COALESCE(m.branchId, fm.homeBranchId) = :branchId)
        ORDER BY t.createdAt DESC, t.id DESC
        """)
    Page<TransferRow> search(
        @Param("status") TransferStatus status,
        @Param("branchId") Long branchId,
        Pageable pageable);
}
