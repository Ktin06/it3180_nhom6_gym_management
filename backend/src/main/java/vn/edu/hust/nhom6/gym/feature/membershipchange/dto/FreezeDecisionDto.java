package vn.edu.hust.nhom6.gym.feature.membershipchange.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;

/** Kết quả duyệt, từ chối yêu cầu bảo lưu (contracts/api.md mục 2, 3). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FreezeDecisionDto(
    Long id,
    FreezeStatus status,
    Long approvedBy,
    OffsetDateTime decidedAt,
    MembershipStatus membershipStatus,
    LocalDate membershipEndDate,
    List<ShiftedUpcomingDto> shiftedUpcoming
) {
    public record ShiftedUpcomingDto(Long membershipId, LocalDate startDate, LocalDate endDate) { }
}
