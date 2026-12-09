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
 * Khóa dòng chi nhánh khi tính/chốt/đánh dấu đã trả bảng lương và truy vấn gộp thống kê ca/chấm công
 * theo nhân viên trong tháng (F13 T046, research R7, R13).
 */
@Repository
@RequiredArgsConstructor
public class HrPayrollLockRepository {

    private final EntityManager entities;

    /** Thống kê ca làm chưa bỏ và ngoại lệ chấm công của một nhân viên trong tháng. */
    public record ShiftAttendanceSummary(
            int scheduledShifts,
            int absentShifts,
            int lateShifts,
            int earlyLeaveShifts) {
        public static final ShiftAttendanceSummary EMPTY = new ShiftAttendanceSummary(0, 0, 0, 0);
    }

    /**
     * Khóa bi quan dòng {@code branches} ở đầu giao dịch để các thao tác tính, chốt, đánh dấu đã trả
     * của cùng chi nhánh chạy tuần tự (BR-F13-17, research R7).
     */
    public void lockBranch(Long branchId) {
        entities.createNativeQuery("SELECT id FROM branches WHERE id = :id FOR UPDATE")
                .setParameter("id", branchId)
                .getResultList();
    }

    /**
     * Khóa chia sẻ dòng {@code branches} khi ghi chấm công: chờ lượt tính, chốt đang chạy và bắt lượt đến sau phải
     * chờ, nhưng không chặn các lượt chấm công khác (BR-F13-17).
     */
    public void shareLockBranch(Long branchId) {
        entities.createNativeQuery("SELECT id FROM branches WHERE id = :id FOR SHARE")
                .setParameter("id", branchId)
                .getResultList();
    }

    /**
     * Truy vấn gộp một lần cho cả danh sách nhân viên: số ca chưa bỏ và số ca vắng, đi muộn, về sớm
     * trong khoảng nửa mở {@code [fromInclusive, toExclusive)} theo {@code shifts.start_at} (NF1, R13).
     */
    @SuppressWarnings("unchecked")
    public Map<Long, ShiftAttendanceSummary> summarizeShiftsByStaffIds(
            Collection<Long> staffIds,
            OffsetDateTime fromInclusive,
            OffsetDateTime toExclusive) {
        if (staffIds == null || staffIds.isEmpty()) {
            return Map.of();
        }
        NativeQuery<Object[]> query = entities.createNativeQuery("""
                SELECT s.staff_id,
                       COUNT(s.id) AS scheduled_shifts,
                       COUNT(CASE WHEN a.status = 'ABSENT' THEN 1 END) AS absent_shifts,
                       COUNT(CASE WHEN a.status = 'LATE' THEN 1 END) AS late_shifts,
                       COUNT(CASE WHEN a.status = 'EARLY_LEAVE' THEN 1 END) AS early_leave_shifts
                FROM shifts s
                LEFT JOIN attendances a ON a.shift_id = s.id
                WHERE s.staff_id IN (:staffIds)
                  AND s.deleted_at IS NULL
                  AND s.start_at >= :from
                  AND s.start_at < :to
                GROUP BY s.staff_id""")
                .unwrap(NativeQuery.class)
                .addScalar("staff_id", StandardBasicTypes.LONG)
                .addScalar("scheduled_shifts", StandardBasicTypes.INTEGER)
                .addScalar("absent_shifts", StandardBasicTypes.INTEGER)
                .addScalar("late_shifts", StandardBasicTypes.INTEGER)
                .addScalar("early_leave_shifts", StandardBasicTypes.INTEGER);
        query.setParameterList("staffIds", staffIds);
        query.setParameter("from", fromInclusive);
        query.setParameter("to", toExclusive);

        Map<Long, ShiftAttendanceSummary> result = new LinkedHashMap<>();
        for (Object[] r : query.getResultList()) {
            Long staffId = (Long) r[0];
            result.put(staffId, new ShiftAttendanceSummary(
                    ((Number) r[1]).intValue(),
                    ((Number) r[2]).intValue(),
                    ((Number) r[3]).intValue(),
                    ((Number) r[4]).intValue()));
        }
        return result;
    }
}
