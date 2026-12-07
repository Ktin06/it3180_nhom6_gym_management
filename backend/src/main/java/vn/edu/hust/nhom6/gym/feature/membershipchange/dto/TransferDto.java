package vn.edu.hust.nhom6.gym.feature.membershipchange.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonInclude;

import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipTransfer;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.TransferStatus;

/** Thông tin yêu cầu chuyển nhượng gói tập (contracts/api.md mục 6, 7). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TransferDto(
    Long id,
    Long fromMembershipId,
    Long toMembershipId,
    Long fromMemberId,
    String fromMemberName,
    Long toMemberId,
    String toMemberName,
    String packageName,
    Long branchId,
    LocalDate endDate,
    Integer remainingSessions,
    int fee,
    Long invoiceId,
    String invoiceCode,
    TransferStatus status,
    OffsetDateTime createdAt
) {
    public static TransferDto of(MembershipTransfer t, String fromMemberName, String toMemberName,
            String packageName, Long branchId, LocalDate endDate, Integer remainingSessions, String invoiceCode) {
        return new TransferDto(
            t.getId(),
            t.getFromMembershipId(),
            t.getToMembershipId(),
            t.getFromMemberId(),
            fromMemberName,
            t.getToMemberId(),
            toMemberName,
            packageName,
            branchId,
            endDate,
            remainingSessions,
            t.getFee(),
            t.getInvoiceId(),
            invoiceCode,
            t.getStatus(),
            t.getCreatedAt()
        );
    }
}
