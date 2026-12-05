package vn.edu.hust.nhom6.gym.feature.sales.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/** Xác định chi nhánh làm việc cho các API kho và bán hàng (research R10, BR-F12-13). */
@Component
@RequiredArgsConstructor
public class SalesScope {

    private final StaffService staffService;
    private final BranchRepository branchRepository;

    /**
     * Chi nhánh cho API kho:
     * - Quản lý chi nhánh: luôn dùng chi nhánh của mình, bỏ qua tham số {@code branchId}.
     * - Chủ chuỗi: bắt buộc truyền {@code branchId} (thiếu → 400, không tồn tại → 404).
     */
    public Long branchForStock(CurrentUser me, Long branchId) {
        if (!me.isOwner()) {
            return staffService.requireBranchId(me.userId());
        }
        if (branchId == null || branchId <= 0) {
            throw new InvalidRequestException("Chủ chuỗi phải chọn chi nhánh (branchId).");
        }
        if (!branchRepository.existsById(branchId)) {
            throw new NotFoundException("Không tìm thấy chi nhánh với id: " + branchId);
        }
        return branchId;
    }

    /** Chi nhánh cho API bán hàng tại quầy (lễ tân hoặc quản lý chi nhánh). */
    public Long branchForCounter(CurrentUser me) {
        return staffService.requireBranchId(me.userId());
    }
}
