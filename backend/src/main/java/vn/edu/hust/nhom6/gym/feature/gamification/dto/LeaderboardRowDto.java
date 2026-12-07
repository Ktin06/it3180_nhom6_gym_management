package vn.edu.hust.nhom6.gym.feature.gamification.dto;

/**
 * Một dòng trên bảng xếp hạng chi nhánh (contracts §2, BR-F19-09). Tuyệt đối không chứa trường định danh
 * cá nhân ({@code memberId}, {@code memberCode}, {@code phone}, {@code email}, {@code fullName}, ảnh).
 */
public record LeaderboardRowDto(
        int rank,
        String displayName,
        int days,
        boolean me) { }
