package vn.edu.hust.nhom6.gym.feature.membershipchange.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipFreeze;

/** Thông tin yêu cầu bảo lưu (contracts/api.md mục 1, 5). */
public record FreezeDto(
    Long id,
    Long membershipId,
    Long memberId,
    String memberName,
    String packageName,
    Long branchId,
    LocalDate fromDate,
    LocalDate toDate,
    int days,
    String reason,
    FreezeStatus status,
    Long requestedBy,
    String requestedByName,
    Long approvedBy,
    OffsetDateTime decidedAt,
    OffsetDateTime createdAt
) {
    public static FreezeDto of(MembershipFreeze f, Long memberId, String memberName, String packageName,
            Long branchId, String requestedByName) {
        return new FreezeDto(
            f.getId(),
            f.getMembershipId(),
            memberId,
            memberName,
            packageName,
            branchId,
            f.getFromDate(),
            f.getToDate(),
            f.days(),
            f.getReason(),
            f.getStatus(),
            f.getRequestedBy(),
            requestedByName,
            f.getApprovedBy(),
            f.getDecidedAt(),
            f.getCreatedAt()
        );
    }
}
