package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;

/**
 * Tiến độ tới một huy hiệu đang dùng mà hội viên chưa đạt (contracts §1, BR-F19-07).
 */
public record BadgeProgressDto(
        String code,
        String name,
        String description,
        String icon,
        RuleType ruleType,
        int threshold,
        int progress) { }
