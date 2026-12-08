package vn.edu.hust.nhom6.gym.feature.branch.dto;

/**
 * Năm con số việc còn dở của chi nhánh trước khi ngừng hoạt động (F18 T022, UC-F18.3, BR-F18-02, contracts/api.md mục 5).
 */
public record BranchOpenItemsDto(
        Long branchId,
        long activeStaff,
        long openMemberships,
        long upcomingClassSessions,
        long upcomingPtSessions,
        long pendingInvoices) {
}
