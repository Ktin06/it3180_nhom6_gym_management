package vn.edu.hust.nhom6.gym.feature.membershipchange.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membership.repository.MembershipRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.CreateFreezeRequest;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeCancelDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeDecisionDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.MembershipFreeze;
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
 * Nghiệp vụ bảo lưu gói tập: tạo, duyệt, từ chối, hủy và kết thúc sớm (UC-F15.1, UC-F15.2, UC-F15.3).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MembershipFreezeService {

    private static final String FREEZE_NOT_FOUND = "Yêu cầu bảo lưu không tồn tại trên hệ thống.";
    private static final String ALREADY_DECIDED = "Yêu cầu bảo lưu đã được xử lý.";

    private final MembershipFreezeRepository freezes;
    private final MembershipTransferRepository transfers;
    private final MembershipRepository memberships;
    private final MemberRepository members;
    private final PackageRepository packages;
    private final StaffService staff;
    private final SystemConfigService configs;
    private final ScheduleLookupRepository scheduleLookup;
    private final AuditLogService auditLogs;
    private final MembershipScope scope;
    private final VnTime vnTime;
    private final EntityManager entities;

    @Transactional
    public FreezeDto create(CurrentUser me, CreateFreezeRequest req) {
        Membership membership = lockMembership(req.membershipId());
        scope.requireInScope(me, membership);

        if (freezes.existsByMembershipIdAndStatus(membership.getId(), FreezeStatus.PENDING)) {
            throw new ConflictException("Gói tập đang có yêu cầu bảo lưu chờ duyệt.");
        }

        Member member = members.findById(membership.getMemberId()).orElseThrow(MembershipScope::notFound);
        Long configBranchId = resolveConfigBranchId(membership, member);

        validateFreezeRules(membership, configBranchId, req.fromDate(), req.toDate());

        String normalizedReason = req.reason() == null || req.reason().isBlank() ? null : req.reason().trim();
        MembershipFreeze saved = freezes.saveAndFlush(MembershipFreeze.create(
            membership.getId(), me.userId(), req.fromDate(), req.toDate(), normalizedReason));

        String packageName = packages.findById(membership.getPackageId())
            .map(GymPackage::getName)
            .orElse("");
        String requesterName = staff.findFullName(me.userId()).orElse(null);

        return FreezeDto.of(saved, member.getId(), member.getFullName(), packageName, configBranchId, requesterName);
    }

    @Transactional
    public FreezeDecisionDto approve(CurrentUser me, Long freezeId) {
        MembershipFreeze freeze = freezes.findById(freezeId).orElseThrow(() -> new NotFoundException(FREEZE_NOT_FOUND));
        Membership membership = lockMembership(freeze.getMembershipId());
        entities.refresh(freeze);
        scope.requireInScope(me, membership);

        if (freeze.getStatus() != FreezeStatus.PENDING) {
            throw new ConflictException(ALREADY_DECIDED);
        }

        Member member = members.findById(membership.getMemberId()).orElseThrow(MembershipScope::notFound);
        Long branchId = resolveConfigBranchId(membership, member);

        validateFreezeRules(membership, branchId, freeze.getFromDate(), freeze.getToDate());

        LocalDate today = vnTime.today();
        OffsetDateTime now = vnTime.now();
        int days = freeze.days();

        LocalDate oldEndDate = membership.getEndDate();
        MembershipStatus oldStatus = membership.getStatus();

        membership.extendEndDate(days);
        membership.incrementFreezeCount();
        if (freeze.getFromDate().equals(today)) {
            membership.freeze();
        }
        freeze.approve(me.userId(), now);

        List<FreezeDecisionDto.ShiftedUpcomingDto> shifted = shiftUpcomingMemberships(membership, days);

        try {
            entities.flush();
        } catch (OptimisticLockingFailureException ex) {
            throw new ConflictException(ALREADY_DECIDED);
        }

        auditLogs.record(
            "APPROVE",
            "membership_freezes",
            freeze.getId(),
            branchId,
            Map.of("status", FreezeStatus.PENDING.name(), "membershipEndDate", oldEndDate.toString(),
                "membershipStatus", oldStatus.name()),
            Map.of("status", FreezeStatus.APPROVED.name(), "membershipEndDate", membership.getEndDate().toString(),
                "membershipStatus", membership.getStatus().name())
        );

        return new FreezeDecisionDto(
            freeze.getId(),
            freeze.getStatus(),
            freeze.getApprovedBy(),
            freeze.getDecidedAt(),
            membership.getStatus(),
            membership.getEndDate(),
            List.copyOf(shifted)
        );
    }

    @Transactional
    public FreezeDecisionDto reject(CurrentUser me, Long freezeId) {
        MembershipFreeze freeze = freezes.findById(freezeId).orElseThrow(() -> new NotFoundException(FREEZE_NOT_FOUND));
        Membership membership = lockMembership(freeze.getMembershipId());
        entities.refresh(freeze);
        scope.requireInScope(me, membership);

        if (freeze.getStatus() != FreezeStatus.PENDING) {
            throw new ConflictException(ALREADY_DECIDED);
        }

        Member member = members.findById(membership.getMemberId()).orElseThrow(MembershipScope::notFound);
        Long branchId = resolveConfigBranchId(membership, member);

        freeze.reject(me.userId(), vnTime.now());
        freezes.saveAndFlush(freeze);

        String endDate = membership.getEndDate().toString();
        auditLogs.record(
            "REJECT",
            "membership_freezes",
            freeze.getId(),
            branchId,
            Map.of("status", FreezeStatus.PENDING.name(), "membershipEndDate", endDate),
            Map.of("status", FreezeStatus.REJECTED.name(), "membershipEndDate", endDate)
        );

        return new FreezeDecisionDto(
            freeze.getId(),
            freeze.getStatus(),
            freeze.getApprovedBy(),
            freeze.getDecidedAt(),
            null,
            null,
            null
        );
    }

    @Transactional
    public FreezeCancelDto cancel(CurrentUser me, Long freezeId) {
        MembershipFreeze freeze = freezes.findById(freezeId).orElseThrow(() -> new NotFoundException(FREEZE_NOT_FOUND));
        Membership membership = lockMembership(freeze.getMembershipId());
        entities.refresh(freeze);
        scope.requireInScope(me, membership);

        if (freeze.getStatus() == FreezeStatus.REJECTED || freeze.getStatus() == FreezeStatus.CANCELLED) {
            throw new ConflictException(ALREADY_DECIDED);
        }

        OffsetDateTime now = vnTime.now();
        if (freeze.getStatus() == FreezeStatus.PENDING) {
            freeze.cancelPending(me.userId(), now);
            freezes.saveAndFlush(freeze);
            return new FreezeCancelDto(
                freeze.getId(), freeze.getStatus(), null, null,
                membership.getStatus(), membership.getEndDate());
        }

        if (me.role() == UserRole.RECEPTIONIST) {
            throw new ForbiddenException("Chỉ quản lý hoặc chủ chuỗi mới được kết thúc bảo lưu sớm.");
        }

        LocalDate today = vnTime.today();
        if (freeze.getToDate().isBefore(today)) {
            throw new ConflictException("Kỳ bảo lưu đã kết thúc.");
        }
        if (membership.getStatus() != MembershipStatus.ACTIVE && membership.getStatus() != MembershipStatus.FROZEN) {
            throw new ConflictException("Gói tập đã hết hạn hoặc không còn hiệu lực.");
        }

        Member member = members.findById(membership.getMemberId()).orElseThrow(MembershipScope::notFound);
        Long branchId = resolveConfigBranchId(membership, member);
        LocalDate oldEndDate = membership.getEndDate();
        MembershipStatus oldStatus = membership.getStatus();

        if (!freeze.getFromDate().isBefore(today)) {
            int returnedDays = freeze.days();
            freeze.cancelApprovedBeforeOrOnStart(me.userId(), now);
            if (membership.getStatus() == MembershipStatus.FROZEN) {
                membership.unfreeze();
            }
            membership.extendEndDate(-returnedDays);
            if (!isExhaustedSession(membership)) {
                shiftUpcomingMemberships(membership, -returnedDays);
            }
            entities.flush();

            auditLogs.record(
                "CANCEL",
                "membership_freezes",
                freeze.getId(),
                branchId,
                Map.of("status", FreezeStatus.APPROVED.name(), "membershipEndDate", oldEndDate.toString(),
                    "membershipStatus", oldStatus.name()),
                Map.of("status", FreezeStatus.CANCELLED.name(), "membershipEndDate", membership.getEndDate().toString(),
                    "membershipStatus", membership.getStatus().name())
            );

            return new FreezeCancelDto(
                freeze.getId(), freeze.getStatus(), null, null,
                membership.getStatus(), membership.getEndDate());
        }

        int returnedDays = (int) (freeze.getToDate().toEpochDay() - today.toEpochDay() + 1);
        LocalDate yesterday = today.minusDays(1);
        freeze.shortenTo(yesterday, me.userId(), now);
        if (membership.getStatus() == MembershipStatus.FROZEN) {
            membership.unfreeze();
        }
        membership.extendEndDate(-returnedDays);
        if (!isExhaustedSession(membership)) {
            shiftUpcomingMemberships(membership, -returnedDays);
        }
        entities.flush();

        auditLogs.record(
            "EARLY_END",
            "membership_freezes",
            freeze.getId(),
            branchId,
            Map.of("toDate", yesterday.plusDays(returnedDays).toString(), "membershipEndDate", oldEndDate.toString(),
                "membershipStatus", oldStatus.name()),
            Map.of("toDate", yesterday.toString(), "membershipEndDate", membership.getEndDate().toString(),
                "membershipStatus", membership.getStatus().name())
        );

        return new FreezeCancelDto(
            freeze.getId(), freeze.getStatus(), freeze.getToDate(), returnedDays,
            membership.getStatus(), membership.getEndDate());
    }

    private static boolean isExhaustedSession(Membership membership) {
        return membership.getPackageType() == PackageType.SESSION
            && (membership.getRemainingSessions() == null || membership.getRemainingSessions() <= 0);
    }

    private List<FreezeDecisionDto.ShiftedUpcomingDto> shiftUpcomingMemberships(Membership membership, int days) {
        List<Membership> upcomings = memberships.findSameType(
            membership.getMemberId(), membership.getPackageType(), membership.getBranchId(),
            List.of(MembershipStatus.UPCOMING));
        List<FreezeDecisionDto.ShiftedUpcomingDto> shifted = new ArrayList<>();
        for (Membership up : upcomings) {
            up.shiftDates(days);
            shifted.add(new FreezeDecisionDto.ShiftedUpcomingDto(up.getId(), up.getStartDate(), up.getEndDate()));
        }
        return shifted;
    }

    private Membership lockMembership(Long membershipId) {
        Membership m = entities.find(Membership.class, membershipId, LockModeType.PESSIMISTIC_WRITE);
        if (m == null) {
            throw MembershipScope.notFound();
        }
        return m;
    }

    private static Long resolveConfigBranchId(Membership membership, Member member) {
        return membership.getBranchId() != null ? membership.getBranchId() : member.getHomeBranchId();
    }

    private void validateFreezeRules(Membership membership, Long configBranchId, LocalDate fromDate, LocalDate toDate) {
        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new BusinessRuleException("Chỉ bảo lưu được gói đang sử dụng.");
        }
        if ((membership.getPackageType() == PackageType.SESSION || membership.getPackageType() == PackageType.PT)
                && (membership.getRemainingSessions() == null || membership.getRemainingSessions() <= 0)) {
            throw new BusinessRuleException("Gói tập đã hết buổi, không thể bảo lưu.");
        }
        if (transfers.existsByFromMembershipIdAndStatus(membership.getId(), TransferStatus.PENDING)) {
            throw new BusinessRuleException("Gói tập đang có yêu cầu chuyển nhượng chờ thanh toán.");
        }

        LocalDate today = vnTime.today();
        if (fromDate.isBefore(today) || fromDate.isAfter(membership.getEndDate())) {
            throw new BusinessRuleException("Ngày bắt đầu bảo lưu phải từ hôm nay đến ngày hết hạn của gói.");
        }
        int minDays = configs.getInt(configBranchId, SystemConfigKeys.FREEZE_MIN_DAYS);
        int maxDays = configs.getInt(configBranchId, SystemConfigKeys.FREEZE_MAX_DAYS);
        long days = toDate.toEpochDay() - fromDate.toEpochDay() + 1;
        if (days < minDays || days > maxDays) {
            throw new BusinessRuleException("Mỗi lần bảo lưu từ " + minDays + " đến " + maxDays + " ngày.");
        }

        int maxTimes = configs.getInt(configBranchId, SystemConfigKeys.FREEZE_MAX_TIMES);
        if (membership.getFreezeCount() >= maxTimes) {
            throw new BusinessRuleException("Gói tập đã bảo lưu tối đa " + maxTimes + " lần.");
        }
        if (freezes.existsByMembershipIdAndStatusAndToDateGreaterThanEqual(
                membership.getId(), FreezeStatus.APPROVED, today)) {
            throw new BusinessRuleException("Gói tập đang có kỳ bảo lưu chưa kết thúc.");
        }

        boolean hasBookedSchedule = false;
        if (membership.getPackageType() == PackageType.PT) {
            hasBookedSchedule = scheduleLookup.countBookedPtSessionsInRange(membership.getId(), fromDate, toDate) > 0;
        } else if (membership.getPackageType() == PackageType.TIME) {
            hasBookedSchedule = scheduleLookup.countBookedClassBookingsInRange(membership.getMemberId(), fromDate, toDate) > 0;
        }
        if (hasBookedSchedule) {
            throw new BusinessRuleException(
                "Hội viên còn lịch lớp hoặc buổi PT đã đặt trong thời gian bảo lưu. Vui lòng hủy lịch trước.");
        }
    }
}
