package vn.edu.hust.nhom6.gym.feature.membershipchange.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonInclude;

import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;

/** Kết quả hủy yêu cầu bảo lưu hoặc kết thúc bảo lưu sớm (contracts/api.md mục 4). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FreezeCancelDto(
    Long id,
    FreezeStatus status,
    LocalDate toDate,
    Integer returnedDays,
    MembershipStatus membershipStatus,
    LocalDate membershipEndDate
) { }
