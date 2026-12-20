package vn.edu.hust.nhom6.gym.feature.membershipchange.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipFreeze;

public interface MembershipFreezeRepository extends JpaRepository<MembershipFreeze, Long> {

    boolean existsByMembershipIdAndStatus(Long membershipId, FreezeStatus status);

    boolean existsByMembershipIdAndStatusAndToDateGreaterThanEqual(
        Long membershipId, FreezeStatus status, LocalDate date);

    @Query("""
        SELECT COUNT(f) > 0 FROM MembershipFreeze f
        WHERE f.membershipId = :membershipId
          AND f.status = 'APPROVED'
          AND f.fromDate <= :date
          AND f.toDate >= :date
        """)
    boolean isFrozenOn(@Param("membershipId") Long membershipId, @Param("date") LocalDate date);

    /** Gói đang FROZEN mà yêu cầu APPROVED gần nhất đã qua ngày kết thúc (to_date < today). */
    @Query("""
        SELECT m FROM Membership m
        WHERE m.status = 'FROZEN'
          AND EXISTS (SELECT 1 FROM MembershipFreeze f WHERE f.membershipId = m.id AND f.status = 'APPROVED')
          AND NOT EXISTS (SELECT 1 FROM MembershipFreeze f WHERE f.membershipId = m.id AND f.status = 'APPROVED'
                          AND f.toDate >= :today)
        ORDER BY m.id
        """)
    List<Membership> findFrozenToUnfreeze(@Param("today") LocalDate today);

    /**
     * Gói đang ACTIVE nằm trong khoảng bảo lưu APPROVED hiệu lực vào ngày today.
     * Bỏ qua gói SESSION đã hết buổi (remaining_sessions <= 0) để tác vụ hết hạn có thể
     * chuyển gói cũ sang EXPIRED và kích hoạt gói nối tiếp.
     */
    @Query("""
        SELECT m FROM Membership m
        WHERE m.status = 'ACTIVE'
          AND NOT (m.packageType = 'SESSION' AND (m.remainingSessions IS NULL OR m.remainingSessions <= 0))
          AND EXISTS (SELECT 1 FROM MembershipFreeze f WHERE f.membershipId = m.id AND f.status = 'APPROVED'
                      AND f.fromDate <= :today AND f.toDate >= :today)
        ORDER BY m.id
        """)
    List<Membership> findActiveToFreeze(@Param("today") LocalDate today);

    record FreezeRow(
        MembershipFreeze freeze,
        Long memberId,
        String memberName,
        String packageName,
        Long branchId
    ) { }

    @Query("""
        SELECT new vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipFreezeRepository$FreezeRow(
            f,
            mem.id,
            mem.fullName,
            p.name,
            COALESCE(m.branchId, mem.homeBranchId)
        )
        FROM MembershipFreeze f
        JOIN Membership m ON m.id = f.membershipId
        JOIN Member mem ON mem.id = m.memberId
        JOIN GymPackage p ON p.id = m.packageId
        WHERE (:status IS NULL OR f.status = :status)
          AND (:memberId IS NULL OR mem.id = :memberId)
          AND (:branchId IS NULL OR COALESCE(m.branchId, mem.homeBranchId) = :branchId)
        ORDER BY f.createdAt DESC, f.id DESC
        """)
    Page<FreezeRow> search(
        @Param("status") FreezeStatus status,
        @Param("memberId") Long memberId,
        @Param("branchId") Long branchId,
        Pageable pageable);
}
