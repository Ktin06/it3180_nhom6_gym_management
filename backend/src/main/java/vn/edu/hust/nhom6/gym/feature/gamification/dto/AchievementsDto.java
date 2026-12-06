package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import java.time.LocalDate;
import java.util.List;

import vn.edu.hust.nhom6.gym.feature.gamification.service.StreakCalculator.StreakStatus;

/**
 * Phản hồi thành tích cá nhân của hội viên ({@code GET /api/v1/me/achievements}, contracts §1).
 */
public record AchievementsDto(
        int currentStreak,
        int longestStreak,
        int totalDays,
        LocalDate lastCheckinDate,
        StreakStatus streakStatus,
        List<EarnedBadgeDto> earned,
        List<BadgeProgressDto> inProgress) { }
