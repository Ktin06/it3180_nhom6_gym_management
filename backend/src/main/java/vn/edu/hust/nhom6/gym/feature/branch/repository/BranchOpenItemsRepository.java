package vn.edu.hust.nhom6.gym.feature.branch.repository;

import java.time.OffsetDateTime;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchOpenItemsDto;

/**
 * Truy vấn chỉ đọc đếm 5 nhóm việc còn dở của chi nhánh trước khi ngừng hoạt động (F18 T022, BR-F18-02, research R4,
 * data-model.md mục 3). Không thêm hàm vào repository của chức năng khác.
 */
@Repository
@RequiredArgsConstructor
public class BranchOpenItemsRepository {
    private final EntityManager entities;

    public BranchOpenItemsDto count(Long branchId, OffsetDateTime now) {
        long activeStaff = countSingle("""
            SELECT COUNT(*)
            FROM staff s
            JOIN users u ON u.id = s.user_id
            WHERE s.branch_id = :branchId
              AND s.status = 'ACTIVE'
              AND u.status = 'ACTIVE'""", branchId, null);

        long openMemberships = countSingle("""
            SELECT COUNT(*)
            FROM memberships
            WHERE branch_id = :branchId
              AND status IN ('PENDING', 'UPCOMING', 'ACTIVE', 'FROZEN')""", branchId, null);

        long upcomingClassSessions = countSingle("""
            SELECT COUNT(DISTINCT cs.id)
            FROM class_sessions cs
            JOIN class_bookings cb ON cb.class_session_id = cs.id
            WHERE cs.branch_id = :branchId
              AND cs.start_at > :now
              AND cs.status <> 'CANCELLED'
              AND cb.status = 'BOOKED'""", branchId, now);

        long upcomingPtSessions = countSingle("""
            SELECT COUNT(*)
            FROM pt_sessions
            WHERE branch_id = :branchId
              AND start_at > :now
              AND status = 'BOOKED'""", branchId, now);

        long pendingInvoices = countSingle("""
            SELECT COUNT(*)
            FROM invoices
            WHERE branch_id = :branchId
              AND status = 'PENDING'""", branchId, null);

        return new BranchOpenItemsDto(branchId, activeStaff, openMemberships,
            upcomingClassSessions, upcomingPtSessions, pendingInvoices);
    }

    private long countSingle(String sql, Long branchId, OffsetDateTime now) {
        var query = entities.createNativeQuery(sql).setParameter("branchId", branchId);
        if (now != null) {
            query.setParameter("now", now);
        }
        return ((Number) query.getSingleResult()).longValue();
    }
}
