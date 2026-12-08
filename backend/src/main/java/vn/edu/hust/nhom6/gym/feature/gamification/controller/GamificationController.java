package vn.edu.hust.nhom6.gym.feature.gamification.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.AchievementsDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.LeaderboardDto;
import vn.edu.hust.nhom6.gym.feature.gamification.service.AchievementService;
import vn.edu.hust.nhom6.gym.feature.gamification.service.LeaderboardService;

/**
 * API thành tích cá nhân và bảng xếp hạng chi nhánh cho hội viên (F19 UC-F19.2, UC-F19.3).
 *
 * <p>Cả hai API đều lấy hội viên và chi nhánh nhà trực tiếp từ JWT của người đăng nhập, không nhận tham số mã hội
 * viên hay chi nhánh từ client (BR-F19-09, research R7).
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MEMBER')")
@Tag(name = "Gamification", description = "Chuỗi ngày tập, huy hiệu và bảng xếp hạng chi nhánh (F19)")
public class GamificationController {
    private final AchievementService achievementService;
    private final LeaderboardService leaderboardService;

    @GetMapping("/achievements")
    @Operation(summary = "Xem thành tích của tôi (chuỗi ngày tập, huy hiệu đã đạt và tiến độ)")
    public AchievementsDto myAchievements(Authentication authentication) {
        return achievementService.getMyAchievements(CurrentUser.from(authentication));
    }

    @GetMapping("/leaderboard")
    @Operation(summary = "Xem bảng xếp hạng chi nhánh nhà trong tháng hiện tại")
    public LeaderboardDto myLeaderboard(Authentication authentication) {
        return leaderboardService.getMyLeaderboard(CurrentUser.from(authentication));
    }
}
