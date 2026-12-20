package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.facility.service.FacilityScope;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService.StaffIdentity;

/** Kiểm thử đơn vị cho {@link FacilityScope} (F11 T003, research R4, BR-F11-01). */
class FacilityScopeTest {

    BranchLookupService branches = mock(BranchLookupService.class);
    StaffService staffService;
    FacilityScope scope;

    @BeforeEach
    void setUp() {
        staffService = mock(StaffService.class);
        scope = new FacilityScope(branches, staffService);
    }

    @Test
    @DisplayName("BR-F11-01: nhân viên chi nhánh luôn nhận branchId của mình qua StaffService.requireActiveStaff, bỏ qua branchId truyền lên")
    void staffResolvesOwnBranchIgnoringParam() {
        when(staffService.requireActiveStaff(10L)).thenReturn(new StaffIdentity(100L, 1L));
        when(staffService.requireActiveStaff(11L)).thenReturn(new StaffIdentity(101L, 1L));
        when(staffService.requireActiveStaff(12L)).thenReturn(new StaffIdentity(102L, 2L));

        assertThat(scope.resolveBranch(new CurrentUser(10L, UserRole.BRANCH_MANAGER), 2L)).isEqualTo(1L);
        assertThat(scope.resolveBranch(new CurrentUser(11L, UserRole.RECEPTIONIST), 2L)).isEqualTo(1L);
        assertThat(scope.resolveBranch(new CurrentUser(12L, UserRole.TRAINER), null)).isEqualTo(2L);
    }

    @Test
    @DisplayName("BR-F11-01: chủ chuỗi nhận mọi chi nhánh (null) hoặc đúng branchId tham số, không gọi StaffService")
    void ownerUsesRequestedBranchOrAll() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);

        when(branches.exists(2L)).thenReturn(true);
        assertThat(scope.resolveBranch(owner, null)).isNull();
        assertThat(scope.resolveBranch(owner, 2L)).isEqualTo(2L);
        verifyNoInteractions(staffService);
    }

    @Test
    @DisplayName("BR-F11-01: hội viên bị từ chối 403; nhân viên không có hồ sơ staff ACTIVE giữ nguyên 403 từ StaffService")
    void rejectsMemberAndInactiveStaff() {
        assertThatThrownBy(() -> scope.resolveBranch(new CurrentUser(50L, UserRole.MEMBER), null))
            .isInstanceOf(ForbiddenException.class);

        when(staffService.requireActiveStaff(99L))
            .thenThrow(new AccessDeniedException("Nhân viên chưa có chi nhánh làm việc hợp lệ."));
        assertThatThrownBy(() -> scope.resolveBranch(new CurrentUser(99L, UserRole.RECEPTIONIST), null))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("BR-F11-01: requireInScope cho qua cùng chi nhánh và chủ chuỗi; ngoài chi nhánh ném NotFoundException (404)")
    void requireInScopeChecksBranchOwnership() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        assertThatCode(() -> scope.requireInScope(owner, 2L)).doesNotThrowAnyException();
        verifyNoInteractions(staffService);

        CurrentUser manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);
        when(staffService.requireActiveStaff(10L)).thenReturn(new StaffIdentity(100L, 1L));

        assertThatCode(() -> scope.requireInScope(manager, 1L)).doesNotThrowAnyException();
        assertThatThrownBy(() -> scope.requireInScope(manager, 2L))
            .isInstanceOf(NotFoundException.class);
        verify(staffService, org.mockito.Mockito.times(2)).requireActiveStaff(10L);
    }
}
