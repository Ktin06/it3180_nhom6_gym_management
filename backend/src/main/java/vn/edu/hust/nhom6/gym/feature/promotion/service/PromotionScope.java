package vn.edu.hust.nhom6.gym.feature.promotion.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Kiểm soát phạm vi chi nhánh cho các thao tác quản lý mã khuyến mãi (F14 T009, BR-F14-09, research R7).
 */
@Component
@RequiredArgsConstructor
public class PromotionScope {
    public static final String PROMOTION_NOT_FOUND = "Mã khuyến mãi không tồn tại trên hệ thống.";
    static final String CHAIN_WIDE_EDIT_FORBIDDEN = "Chỉ chủ chuỗi được sửa mã khuyến mãi toàn chuỗi.";
    static final String BRANCH_NOT_FOUND = "Chi nhánh không tồn tại trên hệ thống.";

    private final StaffService staffService;
    private final BranchLookupService branchLookup;

    /**
     * Xác định {@code branch_id} khi tạo mã:
     * quản lý luôn lấy chi nhánh của mình (bỏ qua {@code requestedBranchId});
     * chủ chuỗi chọn chi nhánh (phải tồn tại, nếu không trả {@code 422}) hoặc {@code null} (toàn chuỗi).
     */
    public Long branchForCreate(CurrentUser me, Long requestedBranchId) {
        if (!me.isOwner()) {
            return staffService.requireBranchId(me.userId());
        }
        if (requestedBranchId == null) {
            return null;
        }
        boolean exists = branchLookup.listAll().stream()
            .map(BranchOptionRow::id)
            .anyMatch(requestedBranchId::equals);
        if (!exists) {
            throw new BusinessRuleException(BRANCH_NOT_FOUND);
        }
        return requestedBranchId;
    }

    /** Kiểm quyền xem một mã: chủ chuỗi xem tất cả; quản lý xem mã chi nhánh mình hoặc toàn chuỗi, chi nhánh khác 404. */
    public void requireReadable(CurrentUser me, Promotion promotion) {
        if (me.isOwner()) {
            return;
        }
        Long callerBranchId = staffService.requireBranchId(me.userId());
        if (promotion.getBranchId() != null && !callerBranchId.equals(promotion.getBranchId())) {
            throw new NotFoundException(PROMOTION_NOT_FOUND);
        }
    }

    /**
     * Kiểm quyền sửa/ngừng/mở lại một mã:
     * quản lý sửa mã chi nhánh khác → {@code 404}; quản lý sửa mã toàn chuỗi → {@code 403}.
     */
    public void requireEditable(CurrentUser me, Promotion promotion) {
        if (me.isOwner()) {
            return;
        }
        Long callerBranchId = staffService.requireBranchId(me.userId());
        if (promotion.getBranchId() == null) {
            throw new ForbiddenException(CHAIN_WIDE_EDIT_FORBIDDEN);
        }
        if (!callerBranchId.equals(promotion.getBranchId())) {
            throw new NotFoundException(PROMOTION_NOT_FOUND);
        }
    }

    /** Chi nhánh quản lý đang làm việc (chỉ dùng cho vai trò quản lý chi nhánh). */
    public Long managerBranchId(CurrentUser me) {
        return staffService.requireBranchId(me.userId());
    }
}
