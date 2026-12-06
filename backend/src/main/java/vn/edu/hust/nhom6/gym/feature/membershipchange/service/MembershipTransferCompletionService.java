package vn.edu.hust.nhom6.gym.feature.membershipchange.service;

import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PaymentConfirmationDto.CompletedTransferDto;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.repository.InvoiceRepository;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membership.repository.MembershipRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipTransfer;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.TransferStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipTransferRepository;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;

/**
 * Tách riêng phần hoàn tất và hủy chuyển nhượng theo hóa đơn F5 để tránh vòng phụ thuộc
 * giữa {@code InvoiceService} và {@code MembershipTransferService} (research R3, R4).
 */
@Service
@RequiredArgsConstructor
public class MembershipTransferCompletionService {

    private final MembershipTransferRepository transfers;
    private final MembershipRepository memberships;
    private final MemberRepository members;
    private final InvoiceRepository invoices;
    private final AuditLogService auditLogs;
    private final VnTime vnTime;
    private final EntityManager entities;

    /**
     * Kiểm tra trước khi thu tiền: nếu hóa đơn gắn chuyển nhượng PENDING mà gói nguồn không còn ACTIVE
     * hoặc đã hết buổi, trả về {@code transferId} để hủy trong giao dịch độc lập {@link #abortUnusable}.
     */
    @Transactional(readOnly = true)
    public Optional<Long> findUnusableTransferId(Long invoiceId) {
        Optional<MembershipTransfer> opt = transfers.findByInvoiceId(invoiceId);
        if (opt.isEmpty() || opt.get().getStatus() != TransferStatus.PENDING) {
            return Optional.empty();
        }
        MembershipTransfer transfer = opt.get();
        Membership from = memberships.findById(transfer.getFromMembershipId()).orElse(null);
        if (!isSourceUsable(from)) {
            return Optional.of(transfer.getId());
        }
        return Optional.empty();
    }

    /**
     * Hủy cả chuyển nhượng và hóa đơn phí trong giao dịch riêng {@code REQUIRES_NEW} (research R4),
     * đảm bảo trạng thái CANCELLED vẫn được giữ lại khi luồng thu tiền chính ném lỗi 422.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void abortUnusable(Long transferId) {
        MembershipTransfer transfer = transfers.findById(transferId).orElse(null);
        if (transfer == null || transfer.getStatus() != TransferStatus.PENDING) {
            return;
        }
        transfer.cancel();
        transfers.saveAndFlush(transfer);
        if (transfer.getInvoiceId() != null) {
            invoices.findById(transfer.getInvoiceId()).ifPresent(inv -> {
                if (inv.isPending()) {
                    inv.cancel();
                    invoices.saveAndFlush(inv);
                }
            });
        }
    }

    /**
     * Hoàn tất chuyển nhượng trong cùng giao dịch với {@code InvoiceService.pay()}:
     * gói cũ TRANSFERRED + flush trước, tạo gói mới ACTIVE cho người nhận, chuyển nhượng COMPLETED, ghi nhật ký.
     */
    @Transactional
    public CompletedTransferDto completeForPaidInvoice(Long invoiceId) {
        Optional<MembershipTransfer> opt = transfers.findByInvoiceId(invoiceId);
        if (opt.isEmpty() || opt.get().getStatus() != TransferStatus.PENDING) {
            return null;
        }
        MembershipTransfer transfer = opt.get();
        Membership from = entities.find(Membership.class, transfer.getFromMembershipId(), LockModeType.PESSIMISTIC_WRITE);
        if (!isSourceUsable(from)) {
            throw new IllegalStateException("Gói nguồn không còn hợp lệ để hoàn tất chuyển nhượng.");
        }

        MembershipStatus oldStatus = from.getStatus();
        from.markTransferred();
        memberships.saveAndFlush(from);

        Membership newMembership = memberships.saveAndFlush(
            Membership.transferredCopy(from, transfer.getToMemberId(), vnTime.today()));

        transfer.complete(newMembership.getId());
        transfers.saveAndFlush(transfer);

        Long branchId = from.getBranchId();
        if (branchId == null) {
            branchId = members.findById(from.getMemberId()).map(Member::getHomeBranchId).orElse(null);
        }

        auditLogs.record(
            "COMPLETE",
            "membership_transfers",
            transfer.getId(),
            branchId,
            Map.of("status", TransferStatus.PENDING.name(), "fromMembershipStatus", oldStatus.name()),
            Map.of("status", TransferStatus.COMPLETED.name(), "fromMembershipStatus", MembershipStatus.TRANSFERRED.name(),
                "toMembershipId", newMembership.getId())
        );

        return new CompletedTransferDto(transfer.getId(), newMembership.getId());
    }

    /** Hủy chuyển nhượng PENDING khi hóa đơn phí bị hủy ở F5 (UC-F15.5 A2). */
    @Transactional
    public void cancelForCancelledInvoice(Long invoiceId) {
        transfers.findByInvoiceId(invoiceId).ifPresent(transfer -> {
            if (transfer.getStatus() == TransferStatus.PENDING) {
                transfer.cancel();
                transfers.saveAndFlush(transfer);
            }
        });
    }

    private static boolean isSourceUsable(Membership from) {
        if (from == null || from.getStatus() != MembershipStatus.ACTIVE) {
            return false;
        }
        if (from.getPackageType() == PackageType.SESSION || from.getPackageType() == PackageType.PT) {
            return from.getRemainingSessions() != null && from.getRemainingSessions() > 0;
        }
        return true;
    }
}
