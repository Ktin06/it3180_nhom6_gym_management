package vn.edu.hust.nhom6.gym.feature.gamification.dto;

import java.util.List;

/**
 * Phản hồi bảng xếp hạng chi nhánh nhà trong tháng hiện tại ({@code GET /api/v1/me/leaderboard}, contracts §2).
 */
public record LeaderboardDto(
        String branchName,
        String month,
        List<LeaderboardRowDto> top,
        Integer myRank,
        int myDays) { }
