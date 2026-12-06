package vn.edu.hust.nhom6.gym.feature.gamification.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

/**
 * Truy vấn <b>chỉ đọc</b> trên các bảng dùng chung ({@code checkins}, {@code members}, {@code branches}) cho F19
 * (research R4, R6, R7). Đặt riêng trong gói {@code gamification} để không sửa repository của F4 hay F2.
 */
@Repository
@RequiredArgsConstructor
public class GamificationQueryRepository {
    private final EntityManager entities;

    /** Hồ sơ hội viên cơ bản tra từ {@code users.id} trong token (research R7). */
    public record MemberProfileRow(Long memberId, Long homeBranchId, String branchName, String fullName) { }

    /** Một dòng thô của bảng xếp hạng tháng trong chi nhánh (research R6). */
    public record LeaderboardQueryRow(Long memberId, String fullName, int days, int rank) { }

    /**
     * Danh sách ngày tập phân biệt theo giờ Việt Nam ({@code checkins.checkin_date}) của hội viên, tăng dần
     * (BR-F19-01, research R4). Đọc dạng chữ {@code YYYY-MM-DD} để không chịu quy đổi múi giờ.
     */
    public List<LocalDate> findDistinctCheckinDates(Long memberId) {
        NativeQuery<Object[]> query = native_("""
            SELECT DISTINCT to_char(c.checkin_date, 'YYYY-MM-DD') AS d
            FROM checkins c
            WHERE c.member_id = :memberId
            ORDER BY d ASC""")
            .addScalar("d", StandardBasicTypes.STRING);
        query.setParameter("memberId", memberId);

        @SuppressWarnings("unchecked")
        List<String> raw = (List<String>) (List<?>) query.getResultList();
        return raw.stream().map(LocalDate::parse).toList();
    }

    /** Tìm hồ sơ hội viên gắn với tài khoản đăng nhập ({@code members.user_id}, chưa xóa mềm). */
    public Optional<MemberProfileRow> findMemberProfileByUserId(Long userId) {
        NativeQuery<Object[]> query = native_("""
            SELECT m.id, m.home_branch_id, b.name AS branch_name, m.full_name
            FROM members m
            JOIN branches b ON b.id = m.home_branch_id
            WHERE m.user_id = :userId
              AND m.deleted_at IS NULL""")
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("home_branch_id", StandardBasicTypes.LONG)
            .addScalar("branch_name", StandardBasicTypes.STRING)
            .addScalar("full_name", StandardBasicTypes.STRING);
        query.setParameter("userId", userId);

        List<Object[]> list = query.getResultList();
        if (list.isEmpty()) {
            return Optional.empty();
        }
        Object[] r = list.getFirst();
        return Optional.of(new MemberProfileRow((Long) r[0], (Long) r[1], (String) r[2], (String) r[3]));
    }

    /**
     * Xếp hạng toàn bộ hội viên {@code ACTIVE} (chưa xóa mềm, kể cả chưa có tài khoản) của chi nhánh nhà có ít nhất
     * 1 ngày tập trong tháng hiện tại theo giờ Việt Nam (BR-F19-08, research R6). Tính cả lượt check-in ở chi nhánh
     * khác. Dùng {@code RANK()} để người bằng điểm có cùng hạng và hạng sau nhảy cóc (1, 1, 3).
     */
    public List<LeaderboardQueryRow> findBranchMonthlyLeaderboard(Long homeBranchId, LocalDate monthStart,
            LocalDate today, OffsetDateTime monthStartUtc) {
        NativeQuery<Object[]> query = native_("""
            SELECT m.id AS member_id,
                   m.full_name,
                   count(DISTINCT c.checkin_date)::int AS days,
                   rank() OVER (ORDER BY count(DISTINCT c.checkin_date) DESC)::int AS rank_pos
            FROM members m
            JOIN checkins c ON c.member_id = m.id
            WHERE m.home_branch_id = :branchId
              AND m.status = 'ACTIVE'
              AND m.deleted_at IS NULL
              AND c.checkin_date BETWEEN :monthStart AND :today
              AND c.checked_in_at >= :monthStartUtc
            GROUP BY m.id, m.full_name
            ORDER BY days DESC, m.id ASC""")
            .addScalar("member_id", StandardBasicTypes.LONG)
            .addScalar("full_name", StandardBasicTypes.STRING)
            .addScalar("days", StandardBasicTypes.INTEGER)
            .addScalar("rank_pos", StandardBasicTypes.INTEGER);
        query.setParameter("branchId", homeBranchId)
            .setParameter("monthStart", monthStart)
            .setParameter("today", today)
            .setParameter("monthStartUtc", monthStartUtc);

        return query.getResultList().stream()
            .map(r -> new LeaderboardQueryRow((Long) r[0], (String) r[1], (Integer) r[2], (Integer) r[3]))
            .toList();
    }

    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> native_(String sql) {
        return entities.createNativeQuery(sql).unwrap(NativeQuery.class);
    }
}
