package vn.edu.hust.nhom6.gym.feature.gamification.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.edu.hust.nhom6.gym.feature.gamification.entity.MemberBadge;

/**
 * Kho lưu trữ huy hiệu hội viên đã đạt (bảng {@code member_badges}, F19).
 */
public interface MemberBadgeRepository extends JpaRepository<MemberBadge, Long> {

    /**
     * Cấp huy hiệu một lần duy nhất cho hội viên; nếu đã có {@code (member_id, badge_id)} thì bỏ qua không lỗi
     * (BR-F19-06, research R5).
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
        INSERT INTO member_badges (member_id, badge_id, earned_at, created_at, updated_at)
        VALUES (:memberId, :badgeId, :earnedAt, now(), now())
        ON CONFLICT (member_id, badge_id) DO NOTHING""", nativeQuery = true)
    int insertIgnore(@Param("memberId") Long memberId,
            @Param("badgeId") Long badgeId,
            @Param("earnedAt") OffsetDateTime earnedAt);

    List<MemberBadge> findByMemberIdOrderByEarnedAtDescIdDesc(Long memberId);

    @Query("SELECT mb.badgeId FROM MemberBadge mb WHERE mb.memberId = :memberId")
    Set<Long> findBadgeIdsByMemberId(@Param("memberId") Long memberId);

    long countByBadgeId(Long badgeId);

    boolean existsByBadgeId(Long badgeId);

    interface BadgeEarnedCount {
        Long getBadgeId();

        long getEarnedCount();
    }

    @Query("SELECT mb.badgeId AS badgeId, COUNT(mb) AS earnedCount FROM MemberBadge mb GROUP BY mb.badgeId")
    List<BadgeEarnedCount> countGroupedByBadgeId();
}
