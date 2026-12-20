package vn.edu.hust.nhom6.gym.feature.membershipchange.service;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.InvoiceLineDraft;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.entity.MemberStatus;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membership.repository.MembershipRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.CreateTransferRequest;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.TransferDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipTransfer;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.TransferStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipFreezeRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipTransferRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.ScheduleLookupRepository;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.GymPackage;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.repository.PackageRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;
import vn.edu.hust.nhom6.gym.feature.systemconfig.service.SystemConfigKeys;
import vn.edu.hust.nhom6.gym.feature.systemconfig.service.SystemConfigService;

/**
 * Nghiệp vụ chuyển nhượng gói tập (UC-F15.4, UC-F15.5, UC-F15.6).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MembershipTransferService {

    private static final Set<MembershipStatus> HELD_OR_WAITING = EnumSet.of(
        MembershipStatus.ACTIVE, MembershipStatus.FROZEN, MembershipStatus.UPCOMING, MembershipStatus.PENDING);

    private final MembershipTransferRepository transfers;
    private final MembershipFreezeRepository freezes;
    private final MembershipRepository memberships;
    private final MemberRepository members;
    private final PackageRepository packages;
    private final StaffService staff;
    private final SystemConfigService configs;
    private final ScheduleLookupRepository scheduleLookup;
    private final InvoiceService invoiceService;
    private final MembershipScope scope;
    private final VnTime vnTime;
    private final EntityManager entities;

    @Transactional
    public TransferDto create(CurrentUser me, CreateTransferRequest req) {
        Membership fromMembership = entities.find(Membership.class, req.fromMembershipId(), LockModeType.PESSIMISTIC_WRITE);
        if (fromMembership == null) {
            throw MembershipScope.notFound();
        }
        scope.requireInScope(me, fromMembership);

        if (transfers.existsByFromMembershipIdAndStatus(fromMembership.getId(), TransferStatus.PENDING)) {
            throw new ConflictException("Gói tập đang có yêu cầu chuyển nhượng chờ thanh toán.");
        }

        Member fromMember = members.findById(fromMembership.getMemberId()).orElseThrow(MembershipScope::notFound);
        Long configBranchId = fromMembership.getBranchId() != null
            ? fromMembership.getBranchId() : fromMember.getHomeBranchId();

        LocalDate today = vnTime.today();
        validateSourceMembership(fromMembership, configBranchId, today);

        Member toMember = members.findById(req.toMemberId())
            .orElseThrow(() -> new NotFoundException("Hội viên nhận không tồn tại trên hệ thống."));
        validateRecipient(fromMembership, toMember);

        int fee = configs.getInt(configBranchId, SystemConfigKeys.TRANSFER_FEE);
        Long invoiceBranchId = staff.requireBranchId(me.userId());
        Invoice invoice = invoiceService.createCounterInvoice(
            me.userId(),
            invoiceBranchId,
            toMember.getId(),
            List.of(InvoiceLineDraft.transferFee("Phí chuyển nhượng gói tập", fee))
        );

        MembershipTransfer saved = transfers.saveAndFlush(MembershipTransfer.create(
            fromMembership.getId(),
            fromMember.getId(),
            toMember.getId(),
            invoice.getId(),
            fee,
            me.userId()
        ));

        String packageName = packages.findById(fromMembership.getPackageId())
            .map(GymPackage::getName)
            .orElse("");

        return TransferDto.of(
            saved,
            fromMember.getFullName(),
            toMember.getFullName(),
            packageName,
            configBranchId,
            fromMembership.getEndDate(),
            fromMembership.getRemainingSessions(),
            invoice.getCode()
        );
    }

    public PageResponse<TransferDto> list(CurrentUser me, TransferStatus status, Long branchId, int page, int size) {
        Long scopedBranchId = me.isOwner() ? branchId : staff.requireBranchId(me.userId());
        var rows = transfers.search(status, scopedBranchId, PageRequest.of(page, size));
        return PageResponse.of(rows, r -> TransferDto.of(
            r.transfer(), r.fromMemberName(), r.toMemberName(), r.packageName(),
            r.branchId(), r.endDate(), r.remainingSessions(), r.invoiceCode()));
    }

    private void validateSourceMembership(Membership m, Long configBranchId, LocalDate today) {
        boolean hasFreeze = freezes.existsByMembershipIdAndStatus(m.getId(), FreezeStatus.PENDING)
            || freezes.existsByMembershipIdAndStatusAndToDateGreaterThanEqual(m.getId(), FreezeStatus.APPROVED, today);
        if (m.getStatus() != MembershipStatus.ACTIVE || hasFreeze) {
            throw new BusinessRuleException("Chỉ chuyển nhượng được gói đang sử dụng, không trong thời gian bảo lưu.");
        }

        int minDays = configs.getInt(configBranchId, SystemConfigKeys.TRANSFER_MIN_DAYS);
        long remainingDays = m.getEndDate().toEpochDay() - today.toEpochDay() + 1;
        if (remainingDays < minDays) {
            throw new BusinessRuleException(
                "Gói tập phải còn ít nhất " + minDays + " ngày mới được chuyển nhượng.");
        }

        if ((m.getPackageType() == PackageType.SESSION || m.getPackageType() == PackageType.PT)
                && (m.getRemainingSessions() == null || m.getRemainingSessions() <= 0)) {
            throw new BusinessRuleException("Gói tập đã hết buổi, không thể chuyển nhượng.");
        }

        boolean hasBooked = false;
        if (m.getPackageType() == PackageType.PT) {
            hasBooked = scheduleLookup.countAllBookedPtSessions(m.getId()) > 0;
        } else if (m.getPackageType() == PackageType.TIME) {
            hasBooked = scheduleLookup.countAllBookedClassBookings(m.getMemberId(), m.getBranchId()) > 0;
        }
        if (hasBooked) {
            throw new BusinessRuleException("Vui lòng hủy các lịch đã đặt của gói trước khi chuyển nhượng.");
        }
    }

    private void validateRecipient(Membership fromMembership, Member toMember) {
        if (toMember.getId().equals(fromMembership.getMemberId())
                || toMember.getStatus() != MemberStatus.ACTIVE
                || toMember.getDeletedAt() != null) {
            throw new BusinessRuleException("Người nhận không hợp lệ.");
        }
        if (fromMembership.getBranchId() != null
                && !fromMembership.getBranchId().equals(toMember.getHomeBranchId())) {
            throw new BusinessRuleException("Người nhận phải thuộc cùng chi nhánh với gói tập.");
        }
        if (!memberships.findSameType(toMember.getId(), fromMembership.getPackageType(),
                fromMembership.getBranchId(), HELD_OR_WAITING).isEmpty()) {
            throw new BusinessRuleException("Người nhận đã có gói cùng loại.");
        }
        if (transfers.existsPendingToMemberWithSameTypeAndScope(
                toMember.getId(), fromMembership.getPackageType(), fromMembership.getBranchId())) {
            throw new BusinessRuleException("Người nhận đang có yêu cầu chuyển nhượng chờ thanh toán cho gói cùng loại.");
        }
    }
}
