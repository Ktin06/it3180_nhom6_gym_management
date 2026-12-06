package vn.edu.hust.nhom6.gym.feature.gamification.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Danh mục huy hiệu toàn chuỗi (bảng {@code badges}, F19).
 *
 * <p>Cột {@code rule} lưu chuỗi JSONB ({@link BadgeRule#toJson()}) tương tự {@code WorkoutPlan.content}, để
 * entity không phụ thuộc bộ ánh xạ JSON của Hibernate. Cột {@code icon_url} lưu khóa biểu tượng cố định trên
 * giao diện (ví dụ {@code rocket}, {@code fire}).
 */
@Entity
@Table(name = "badges")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Badge extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "icon_url", length = 500)
    private String iconUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String rule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BadgeStatus status;

    public static Badge create(String code, String name, String description, String iconUrl, BadgeRule badgeRule) {
        Badge badge = new Badge();
        badge.code = code;
        badge.name = name;
        badge.description = description;
        badge.iconUrl = iconUrl;
        badge.rule = badgeRule.toJson();
        badge.status = BadgeStatus.ACTIVE;
        return badge;
    }

    public BadgeRule parsedRule() {
        return BadgeRule.fromJson(rule);
    }

    public void update(String name, String description, String iconUrl, BadgeRule badgeRule) {
        this.name = name;
        this.description = description;
        this.iconUrl = iconUrl;
        this.rule = badgeRule.toJson();
    }

    public void deactivate() {
        this.status = BadgeStatus.INACTIVE;
    }

    public void activate() {
        this.status = BadgeStatus.ACTIVE;
    }
}
