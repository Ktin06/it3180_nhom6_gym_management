package vn.edu.hust.nhom6.gym.feature.branch.dto;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

import com.fasterxml.jackson.annotation.JsonProperty;

import vn.edu.hust.nhom6.gym.feature.branch.entity.Branch;
import vn.edu.hust.nhom6.gym.feature.branch.entity.BranchStatus;

/** Thông tin chi nhánh trả về từ các API quản lý chi nhánh (F18 T009, contracts/api.md mục 1). */
public record BranchDto(
        Long id,
        String code,
        String name,
        String address,
        String phone,
        String openTime,
        String closeTime,
        Integer capacity,
        BranchStatus status,
        @JsonProperty("isDefault") boolean isDefault,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    public static BranchDto of(Branch branch) {
        return new BranchDto(
            branch.getId(),
            branch.getCode(),
            branch.getName(),
            branch.getAddress(),
            branch.getPhone(),
            branch.getOpenTime().format(HOUR_MINUTE),
            branch.getCloseTime().format(HOUR_MINUTE),
            branch.getCapacity(),
            branch.getStatus(),
            branch.isDefaultBranch(),
            branch.getCreatedAt(),
            branch.getUpdatedAt());
    }
}
