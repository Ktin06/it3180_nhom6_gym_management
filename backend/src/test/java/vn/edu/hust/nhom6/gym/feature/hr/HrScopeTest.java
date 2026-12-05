package vn.edu.hust.nhom6.gym.feature.hr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.hr.service.HrScope;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

class HrScopeTest {

    private StaffService staffService;
    private BranchLookupService branchLookupService;
    private HrScope hrScope;

    @BeforeEach
    void setUp() {
        staffService = mock(StaffService.class);
        branchLookupService = mock(BranchLookupService.class);
        hrScope = new HrScope(staffService, branchLookupService);
        when(branchLookupService.listAll()).thenReturn(List.of(
                new BranchOptionRow(1L, "CN01", "Chi nhánh 1", "ACTIVE"),
                new BranchOptionRow(2L, "CN02", "Chi nhánh 2", "ACTIVE")));
    }

    @Test
    @DisplayName("SUPER_ADMIN thiếu branchId bị 400")
    void ownerRequiresBranchId() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        assertThatThrownBy(() -> hrScope.resolveBranch(owner, null))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Chủ chuỗi cần chọn chi nhánh.");
    }

    @Test
    @DisplayName("SUPER_ADMIN truyền branchId không tồn tại bị 404")
    void ownerUnknownBranchIs404() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        assertThatThrownBy(() -> hrScope.resolveBranch(owner, 999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Không tìm thấy chi nhánh.");
    }

    @Test
    @DisplayName("BRANCH_MANAGER truyền branchId chi nhánh khác bị 403")
    void managerCrossBranchQueryIs403() {
        CurrentUser manager = new CurrentUser(2L, UserRole.BRANCH_MANAGER);
        when(staffService.requireBranchId(2L)).thenReturn(1L);
        assertThatThrownBy(() -> hrScope.resolveBranch(manager, 2L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Bạn không có quyền thực hiện thao tác này.");
    }

    @Test
    @DisplayName("BRANCH_MANAGER không truyền branchId lấy chi nhánh của mình")
    void managerDefaultsToOwnBranch() {
        CurrentUser manager = new CurrentUser(2L, UserRole.BRANCH_MANAGER);
        when(staffService.requireBranchId(2L)).thenReturn(1L);
        BranchOptionRow resolved = hrScope.resolveBranch(manager, null);
        assertThat(resolved.id()).isEqualTo(1L);
        assertThat(resolved.name()).isEqualTo("Chi nhánh 1");
    }

    @Test
    @DisplayName("RECEPTIONIST gọi resolveBranch bị 403")
    void receptionistIsForbidden() {
        CurrentUser receptionist = new CurrentUser(3L, UserRole.RECEPTIONIST);
        assertThatThrownBy(() -> hrScope.resolveBranch(receptionist, 1L))
                .isInstanceOf(ForbiddenException.class);
    }
}
