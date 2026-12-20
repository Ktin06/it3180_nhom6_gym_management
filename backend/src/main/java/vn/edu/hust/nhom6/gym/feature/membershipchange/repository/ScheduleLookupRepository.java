package vn.edu.hust.nhom6.gym.feature.membershipchange.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.time.VnTime;

/**
 * Truy vấn chỉ đọc sang bảng {@code pt_sessions} và {@code class_bookings} (research R6),
 * tránh thêm hàm vào repository của F8/F9.
 */
@Repository
@RequiredArgsConstructor
public class ScheduleLookupRepository {

    private final EntityManager entities;
    private final VnTime vnTime;

    public long countBookedPtSessionsInRange(Long membershipId, LocalDate fromDate, LocalDate toDate) {
        OffsetDateTime fromStart = vnTime.dayStart(fromDate);
        OffsetDateTime toEndExclusive = vnTime.dayEnd(toDate);
        Number count = (Number) entities.createNativeQuery("""
            SELECT COUNT(*) FROM pt_sessions
            WHERE membership_id = :membershipId
              AND status = 'BOOKED'
              AND start_at >= :fromStart
              AND start_at < :toEndExclusive
            """)
            .setParameter("membershipId", membershipId)
            .setParameter("fromStart", fromStart)
            .setParameter("toEndExclusive", toEndExclusive)
            .getSingleResult();
        return count.longValue();
    }

    public long countBookedClassBookingsInRange(Long memberId, LocalDate fromDate, LocalDate toDate) {
        Number count = (Number) entities.createNativeQuery("""
            SELECT COUNT(*) FROM class_bookings cb
            JOIN class_sessions cs ON cs.id = cb.class_session_id
            WHERE cb.member_id = :memberId
              AND cb.status = 'BOOKED'
              AND cs.occurrence_date >= :fromDate
              AND cs.occurrence_date <= :toDate
            """)
            .setParameter("memberId", memberId)
            .setParameter("fromDate", fromDate)
            .setParameter("toDate", toDate)
            .getSingleResult();
        return count.longValue();
    }

    public long countAllBookedPtSessions(Long membershipId) {
        Number count = (Number) entities.createNativeQuery("""
            SELECT COUNT(*) FROM pt_sessions
            WHERE membership_id = :membershipId
              AND status = 'BOOKED'
            """)
            .setParameter("membershipId", membershipId)
            .getSingleResult();
        return count.longValue();
    }

    public long countAllBookedClassBookings(Long memberId, Long branchId) {
        OffsetDateTime now = vnTime.now();
        if (branchId == null) {
            Number count = (Number) entities.createNativeQuery("""
                SELECT COUNT(*) FROM class_bookings cb
                JOIN class_sessions cs ON cs.id = cb.class_session_id
                WHERE cb.member_id = :memberId
                  AND cb.status = 'BOOKED'
                  AND cs.end_at > :now
                """)
                .setParameter("memberId", memberId)
                .setParameter("now", now)
                .getSingleResult();
            return count.longValue();
        }
        Number count = (Number) entities.createNativeQuery("""
            SELECT COUNT(*) FROM class_bookings cb
            JOIN class_sessions cs ON cs.id = cb.class_session_id
            WHERE cb.member_id = :memberId
              AND cb.status = 'BOOKED'
              AND cs.end_at > :now
              AND cs.branch_id = :branchId
            """)
            .setParameter("memberId", memberId)
            .setParameter("now", now)
            .setParameter("branchId", branchId)
            .getSingleResult();
        return count.longValue();
    }
}
