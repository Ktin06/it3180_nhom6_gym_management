package vn.edu.hust.nhom6.gym.feature.gamification.entity;

/**
 * Trạng thái sử dụng của một huy hiệu trong danh mục (F19, {@code badges.status}).
 * Chỉ huy hiệu {@link #ACTIVE} mới được xét cấp mới; huy hiệu {@link #INACTIVE} vẫn giữ nguyên với hội viên đã đạt.
 */
public enum BadgeStatus {
    ACTIVE,
    INACTIVE
}
