package vn.edu.hust.nhom6.gym.feature.facility.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Xác định phạm vi chi nhánh cho các API cơ sở vật chất và thiết bị (F11, BR-F11-01, research R4, R10):
 * <ul>
 *   <li>{@code SUPER_ADMIN}: không có dòng {@code staff}; xem mọi chi nhánh ({@code null}) hoặc lọc theo {@code branchId}.</li>
 *   <li>{@code BRANCH_MANAGER}, {@code RECEPTIONIST}, {@code TRAINER}: luôn lấy {@code branchId} qua
 *       {@link StaffService#requireActiveStaff(Long)}, bỏ qua {@code branchId} gửi lên.</li>
 *   <li>Ngoài chi nhánh khi truy cập bản ghi cụ thể trả {@code 404} để không lộ sự tồn tại.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class FacilityScope {
    private static final String FORBIDDEN_MESSAGE = "Bạn không có quyền truy cập chức năng cơ sở vật chất.";
    private static final String OUT_OF_SCOPE_MESSAGE = "Không tìm thấy dữ liệu trong chi nhánh.";

    private final BranchLookupService branches;
    private final StaffService staffService;

    /**
     * Chi nhánh áp dụng cho thao tác đọc danh sách. Trả {@code null} nếu chủ chuỗi xem toàn chuỗi.
     */
    public Long resolveBranch(CurrentUser me, Long requestedBranchId) {
        if (me.isOwner()) {
            if (requestedBranchId != null && !branches.exists(requestedBranchId)) {
                throw new NotFoundException("Không tìm thấy chi nhánh.");
            }
            return requestedBranchId;
        }
        return requireStaffBranchId(me);
    }

    /**
     * Kiểm tra bản ghi thuộc {@code entityBranchId} có nằm trong phạm vi chi nhánh của người gọi không.
     *
     * @throws NotFoundException (404) khi nhân viên chi nhánh truy cập bản ghi của chi nhánh khác
     */
    public void requireInScope(CurrentUser me, Long entityBranchId) {
        if (me.isOwner()) {
            return;
        }
        Long callerBranchId = requireStaffBranchId(me);
        if (!callerBranchId.equals(entityBranchId)) {
            throw new NotFoundException(OUT_OF_SCOPE_MESSAGE);
        }
    }

    private Long requireStaffBranchId(CurrentUser me) {
        if (me.role() != UserRole.BRANCH_MANAGER
                && me.role() != UserRole.RECEPTIONIST
                && me.role() != UserRole.TRAINER) {
            throw new ForbiddenException(FORBIDDEN_MESSAGE);
        }
        return staffService.requireActiveStaff(me.userId()).branchId();
    }
}
