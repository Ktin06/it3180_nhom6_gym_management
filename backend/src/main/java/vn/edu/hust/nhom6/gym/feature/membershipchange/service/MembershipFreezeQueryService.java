package vn.edu.hust.nhom6.gym.feature.membershipchange.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.membership.repository.MembershipRepository;
import vn.edu.hust.nhom6.gym.feature.membershipchange.dto.FreezeDto;
import vn.edu.hust.nhom6.gym.feature.membershipchange.entity.FreezeStatus;
import vn.edu.hust.nhom6.gym.feature.membershipchange.repository.MembershipFreezeRepository;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Truy vấn danh sách bảo lưu, tra cứu kỳ bảo lưu cho F8/F9 và tác vụ nền 00:00 (T018, T037, T049, T050).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MembershipFreezeQueryService {

    private final MembershipFreezeRepository freezes;
    private final MembershipRepository memberships;
    private final StaffService staff;

    public PageResponse<FreezeDto> list(CurrentUser me, FreezeStatus status, Long memberId, Long branchId,
            int page, int size) {
        Long scopedBranchId = me.isOwner() ? branchId : staff.requireBranchId(me.userId());
        var rows = freezes.search(status, memberId, scopedBranchId, PageRequest.of(page, size));
        Map<Long, String> requesterNames = new HashMap<>();
        return PageResponse.of(rows, r -> {
            String reqName = requesterNames.computeIfAbsent(
                r.freeze().getRequestedBy(),
                id -> staff.findFullName(id).orElse(null));
            return FreezeDto.of(
                r.freeze(), r.memberId(), r.memberName(), r.packageName(), r.branchId(), reqName);
        });
    }

    /**
     * Tác vụ nền đầu ngày (T018, research R5): gỡ FROZEN cho gói đã qua {@code to_date},
     * rồi bật FROZEN cho gói tới ngày {@code from_date}. Phải chạy trước {@code expireOverdue}.
     */
    @Transactional
    public void applyDailyFreezes(LocalDate today) {
        for (Membership m : freezes.findFrozenToUnfreeze(today)) {
            m.unfreeze();
            memberships.saveAndFlush(m);
        }
        for (Membership m : freezes.findActiveToFreeze(today)) {
            m.freeze();
            memberships.saveAndFlush(m);
        }
    }

    /** Kiểm tra gói có đang nằm trong kỳ bảo lưu APPROVED vào ngày {@code date} hay không (T050). */
    public boolean isFrozenOn(Long membershipId, LocalDate date) {
        return freezes.isFrozenOn(membershipId, date);
    }

    /** Kiểm tra hội viên có ít nhất một gói TIME ACTIVE dùng được tại chi nhánh và không bị bảo lưu vào {@code date} (T049). */
    public boolean hasUnfrozenActiveTimePackage(Long memberId, Long branchId, LocalDate date) {
        return memberships.findUsable(memberId, branchId, PackageType.TIME, date).stream()
            .anyMatch(m -> !freezes.isFrozenOn(m.getId(), date));
    }
}
