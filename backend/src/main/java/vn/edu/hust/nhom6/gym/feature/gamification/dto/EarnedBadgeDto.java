package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonProperty;

import vn.edu.hust.nhom6.gym.feature.gamification.entity.RuleType;

/**
 * Một huy hiệu hội viên đã đạt (contracts §1, BR-F19-07).
 */
public record EarnedBadgeDto(
        String code,
        String name,
        String description,
        String icon,
        RuleType ruleType,
        int threshold,
        OffsetDateTime earnedAt,
        @JsonProperty("isNew") boolean isNew) { }
