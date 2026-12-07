package vn.edu.hust.nhom6.gym.feature.gamification.entity;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Huy hiệu hội viên đã đạt (bảng {@code member_badges}, F19). Chỉ thêm mới, không sửa, không xóa (BR-F19-06).
 * Ràng buộc duy nhất {@code (member_id, badge_id)} đảm bảo mỗi hội viên chỉ nhận mỗi huy hiệu tối đa một lần.
 */
@Entity
@Table(name = "member_badges")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberBadge extends BaseEntity {

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "badge_id", nullable = false)
    private Long badgeId;

    @Column(name = "earned_at", nullable = false)
    private OffsetDateTime earnedAt;

    public static MemberBadge create(Long memberId, Long badgeId, OffsetDateTime earnedAt) {
        MemberBadge mb = new MemberBadge();
        mb.memberId = memberId;
        mb.badgeId = badgeId;
        mb.earnedAt = earnedAt;
        return mb;
    }
}
