package vn.edu.hust.nhom6.gym.feature.hr.service;

import java.util.Objects;
import org.springframework.stereotype.Component;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.hr.dto.HrBranchDto;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Xử lý phạm vi chi nhánh và phân quyền cho các API nhân sự (F13).
 */
@Component
public class HrScope {

    private static final String MSG_MISSING_BRANCH = "Chủ chuỗi cần chọn chi nhánh.";
    private static final String MSG_BRANCH_NOT_FOUND = "Không tìm thấy chi nhánh.";
    private static final String MSG_FORBIDDEN = "Bạn không có quyền thực hiện thao tác này.";

    private final StaffService staffService;
    private final BranchLookupService branchLookupService;

    public HrScope(StaffService staffService, BranchLookupService branchLookupService) {
        this.staffService = staffService;
        this.branchLookupService = branchLookupService;
    }

    /**
     * Xác định chi nhánh áp dụng theo vai trò người dùng hiện tại.
     *
     * @param user người dùng đang đăng nhập
     * @param requestedBranchId branchId từ query/request (bắt buộc với SUPER_ADMIN)
     * @return thông tin chi nhánh mục tiêu
     */
    public BranchOptionRow resolveBranch(CurrentUser user, Long requestedBranchId) {
        Long targetBranchId;
        if (user.isOwner()) {
            if (requestedBranchId == null) {
                throw new InvalidRequestException(MSG_MISSING_BRANCH);
            }
            targetBranchId = requestedBranchId;
        } else if (user.role() == UserRole.BRANCH_MANAGER) {
            targetBranchId = staffService.requireBranchId(user.userId());
            if (requestedBranchId != null && !Objects.equals(requestedBranchId, targetBranchId)) {
                throw new ForbiddenException(MSG_FORBIDDEN);
            }
        } else {
            throw new ForbiddenException(MSG_FORBIDDEN);
        }

        return branchLookupService.listAll().stream()
                .filter(b -> Objects.equals(b.id(), targetBranchId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(MSG_BRANCH_NOT_FOUND));
    }

    /**
     * Yêu cầu bản ghi mục tiêu thuộc đúng chi nhánh của người thao tác.
     */
    public void requireSameBranch(Long expectedBranchId, Long targetBranchId) {
        if (!Objects.equals(expectedBranchId, targetBranchId)) {
            throw new ForbiddenException(MSG_FORBIDDEN);
        }
    }

    public HrBranchDto toDto(BranchOptionRow branch) {
        return new HrBranchDto(branch.id(), branch.name());
    }
}
