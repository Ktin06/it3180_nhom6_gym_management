package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import java.time.OffsetDateTime;

import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;

/**
 * Thông tin một huy hiệu trong danh mục quản lý của chủ chuỗi (contracts §3–§6).
 */
public record BadgeDto(
        Long id,
        String code,
        String name,
        String description,
        String icon,
        RuleType ruleType,
        int threshold,
        BadgeStatus status,
        long earnedCount,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) { }
