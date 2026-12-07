package vn.edu.hust.nhom6.gym.feature.hr.repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

/**
 * Truy vấn SQL native chỉ đọc lên bảng {@code pt_sessions} trong phạm vi gói {@code feature/hr}
 * (F13 T045, BR-F13-12, BR-F13-15, research R2, R6). Không thêm hàm vào gói {@code feature/trainer}.
 */
@Repository
@RequiredArgsConstructor
public class HrPtSessionRepository {

    private final EntityManager entities;

    /** Tổng hoa hồng và số buổi PT {@code DONE} của một huấn luyện viên trong tháng. */
    public record PtCommissionSummary(long commissionAmount, int doneCount) {
        public static final PtCommissionSummary EMPTY = new PtCommissionSummary(0L, 0);
    }

    /**
     * Tính tổng {@code commission_amount} và đếm số buổi {@code DONE} theo {@code trainer_id}
     * trong khoảng nửa mở {@code [fromInclusive, toExclusive)} theo ngày tập {@code start_at}.
     * Không lọc {@code branch_id} của buổi (BR-F13-12).
     */
    @SuppressWarnings("unchecked")
    public Map<Long, PtCommissionSummary> sumDoneByTrainerIds(
            Collection<Long> trainerIds,
            OffsetDateTime fromInclusive,
            OffsetDateTime toExclusive) {
        if (trainerIds == null || trainerIds.isEmpty()) {
            return Map.of();
        }
        NativeQuery<Object[]> query = entities.createNativeQuery("""
                SELECT trainer_id,
                       COALESCE(SUM(commission_amount), 0) AS total_commission,
                       COUNT(*) AS done_count
                FROM pt_sessions
                WHERE trainer_id IN (:trainerIds)
                  AND status = 'DONE'
                  AND start_at >= :from
                  AND start_at < :to
                GROUP BY trainer_id""")
                .unwrap(NativeQuery.class)
                .addScalar("trainer_id", StandardBasicTypes.LONG)
                .addScalar("total_commission", StandardBasicTypes.LONG)
                .addScalar("done_count", StandardBasicTypes.INTEGER);
        query.setParameterList("trainerIds", trainerIds);
        query.setParameter("from", fromInclusive);
        query.setParameter("to", toExclusive);

        Map<Long, PtCommissionSummary> result = new LinkedHashMap<>();
        for (Object[] r : query.getResultList()) {
            Long trainerId = (Long) r[0];
            long commission = ((Number) r[1]).longValue();
            int doneCount = ((Number) r[2]).intValue();
            result.put(trainerId, new PtCommissionSummary(commission, doneCount));
        }
        return result;
    }

    /**
     * Đếm số buổi PT còn ở trạng thái {@code BOOKED} trong khoảng {@code [fromInclusive, toExclusive)}
     * của danh sách huấn luyện viên để chặn chốt bảng lương (BR-F13-15, research R8).
     */
    @SuppressWarnings("unchecked")
    public long countBookedByTrainerIds(
            Collection<Long> trainerIds,
            OffsetDateTime fromInclusive,
            OffsetDateTime toExclusive) {
        if (trainerIds == null || trainerIds.isEmpty()) {
            return 0L;
        }
        NativeQuery<Long> query = entities.createNativeQuery("""
                SELECT COUNT(*) AS booked_count
                FROM pt_sessions
                WHERE trainer_id IN (:trainerIds)
                  AND status = 'BOOKED'
                  AND start_at >= :from
                  AND start_at < :to""")
                .unwrap(NativeQuery.class)
                .addScalar("booked_count", StandardBasicTypes.LONG);
        query.setParameterList("trainerIds", trainerIds);
        query.setParameter("from", fromInclusive);
        query.setParameter("to", toExclusive);

        Long count = query.getSingleResult();
        return count == null ? 0L : count;
    }
}
