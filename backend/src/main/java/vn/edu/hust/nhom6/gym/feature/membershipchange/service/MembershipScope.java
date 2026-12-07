package vn.edu.hust.nhom6.gym.feature.membershipchange.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;
import vn.edu.hust.nhom6.gym.feature.membership.entity.Membership;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Kiểm tra phạm vi chi nhánh cho gói tập trong F15 (research R8, BR-F15-12).
 * Ngoài phạm vi trả 404 như không tồn tại, không lộ gói của chi nhánh khác.
 */
@Component
@RequiredArgsConstructor
public class MembershipScope {

    private final StaffService staff;
    private final MemberRepository members;

    public void requireInScope(CurrentUser me, Membership membership) {
        if (me.isOwner()) {
            return;
        }
        Long staffBranchId = staff.requireBranchId(me.userId());
        if (membership.getBranchId() != null) {
            if (!staffBranchId.equals(membership.getBranchId())) {
                throw notFound();
            }
            return;
        }
        Member owner = members.findById(membership.getMemberId()).orElseThrow(MembershipScope::notFound);
        if (!staffBranchId.equals(owner.getHomeBranchId())) {
            throw notFound();
        }
    }

    public static NotFoundException notFound() {
        return new NotFoundException("Gói tập không tồn tại trên hệ thống.");
    }
}
