package vn.edu.hust.nhom6.gym.feature.membershipchange.service;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.PaymentConfirmationDto.CompletedTransferDto;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.InvoiceStatus;
import vn.edu.hust.nhom6.gym.feature.invoice.repository.InvoiceRepository;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membership.repository.MembershipRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipTransfer;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.TransferStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipFreezeRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipTransferRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.ScheduleLookupRepository;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;

/**
 * Tách riêng phần hoàn tất và hủy chuyển nhượng theo hóa đơn F5 để tránh vòng phụ thuộc
 * giữa {@code InvoiceService} và {@code MembershipTransferService} (research R3, R4).
 */
@Service
@RequiredArgsConstructor
public class MembershipTransferCompletionService {

    private static final Set<MembershipStatus> HELD_OR_WAITING = EnumSet.of(
        MembershipStatus.ACTIVE, MembershipStatus.FROZEN, MembershipStatus.UPCOMING, MembershipStatus.PENDING);

    private final MembershipTransferRepository transfers;
    private final MembershipFreezeRepository freezes;
    private final MembershipRepository memberships;
    private final MemberRepository members;
    private final InvoiceRepository invoices;
    private final ScheduleLookupRepository scheduleLookup;
    private final AuditLogService auditLogs;
    private final VnTime vnTime;
    private final EntityManager entities;

    /**
     * Khóa {@code PESSIMISTIC_WRITE} lên gói nguồn và kiểm tra lại điều kiện trước khi {@code InvoiceService.pay()}
     * ghi {@code PAID}:
     * <ul>
     *   <li>Nếu gói nguồn không còn hợp lệ (hết buổi, không ACTIVE, quá hạn {@code end_date < today}, hoặc có bảo lưu),
     *       trả về {@code transferId} để {@code InvoiceService.pay()} hủy cả chuyển nhượng và hóa đơn trong giao dịch
     *       {@link #abortUnusable} ({@code REQUIRES_NEW}).</li>
     *   <li>Nếu người nhận đã có gói cùng loại trong lúc chờ thu phí (BR-F15-08), ném {@link BusinessRuleException} (422)
     *       và giữ hóa đơn ở PENDING để lễ tân hủy tay (UC-F15.5 A3).</li>
     * </ul>
     */
    @Transactional
    public Optional<Long> lockAndValidateBeforePay(Long invoiceId) {
        Optional<MembershipTransfer> opt = transfers.findByInvoiceId(invoiceId);
        if (opt.isEmpty() || opt.get().getStatus() != TransferStatus.PENDING) {
            return Optional.empty();
        }
        MembershipTransfer transfer = opt.get();
        Membership from = entities.find(Membership.class, transfer.getFromMembershipId(), LockModeType.PESSIMISTIC_WRITE);
        LocalDate today = vnTime.today();
        if (!isSourceUsable(from, today)) {
            return Optional.of(transfer.getId());
        }
        if (hasPendingSchedule(from)) {
            throw new BusinessRuleException("Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng.");
        }
        if (!memberships.findSameType(transfer.getToMemberId(), from.getPackageType(),
                from.getBranchId(), HELD_OR_WAITING).isEmpty()) {
            throw new BusinessRuleException("Người nhận đã có gói cùng loại.");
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
                    auditLogs.record(
                        AuditLogService.CANCEL,
                        "invoices",
                        inv.getId(),
                        inv.getBranchId(),
                        Map.of("status", InvoiceStatus.PENDING.name(), "total", inv.getTotal()),
                        Map.of("status", InvoiceStatus.CANCELLED.name())
                    );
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
        LocalDate today = vnTime.today();
        if (!isSourceUsable(from, today)) {
            throw new BusinessRuleException(
                "Gói tập đã hết buổi hoặc không còn sử dụng được. Yêu cầu chuyển nhượng và hóa đơn phí đã bị hủy.");
        }
        if (hasPendingSchedule(from)) {
            throw new BusinessRuleException("Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng.");
        }

        MembershipStatus oldStatus = from.getStatus();
        from.markTransferred();
        memberships.saveAndFlush(from);

        Membership newMembership = memberships.saveAndFlush(
            Membership.transferredCopy(from, transfer.getToMemberId(), today));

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
            Map.of("status", TransferStatus.PENDING.name(), "fromMembershipStatus", oldStatus.name(),
                "membershipEndDate", from.getEndDate().toString()),
            Map.of("status", TransferStatus.COMPLETED.name(), "fromMembershipStatus", MembershipStatus.TRANSFERRED.name(),
                "toMembershipId", newMembership.getId(), "membershipEndDate", newMembership.getEndDate().toString())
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

    private boolean hasPendingSchedule(Membership from) {
        if (from.getPackageType() == PackageType.PT) {
            return scheduleLookup.countAllBookedPtSessions(from.getId()) > 0;
        }
        if (from.getPackageType() == PackageType.TIME) {
            return scheduleLookup.countAllBookedClassBookings(from.getMemberId(), from.getBranchId()) > 0;
        }
        return false;
    }

    private boolean isSourceUsable(Membership from, LocalDate today) {
        if (from == null || from.getStatus() != MembershipStatus.ACTIVE || from.getEndDate().isBefore(today)) {
            return false;
        }
        if ((from.getPackageType() == PackageType.SESSION || from.getPackageType() == PackageType.PT)
                && (from.getRemainingSessions() == null || from.getRemainingSessions() <= 0)) {
            return false;
        }
        return !freezes.existsByMembershipIdAndStatus(from.getId(), FreezeStatus.PENDING)
            && !freezes.existsByMembershipIdAndStatusAndToDateGreaterThanEqual(
                from.getId(), FreezeStatus.APPROVED, today);
    }
}
