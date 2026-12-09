package vn.edu.hust.nhom6.gym.feature.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportBranchDto;
import vn.edu.hust.nhom6.gym.feature.report.dto.ReportScopeType;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver;
import vn.edu.hust.nhom6.gym.feature.report.service.ReportScopeResolver.ReportScope;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/** Kiểm thử đơn vị kiểm tra kỳ báo cáo và thứ tự thông báo lỗi (T006, BR-F16-02). */
class ReportScopeResolverTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    private StaffService staff;
    private BranchLookupService branches;
    private ReportScopeResolver resolver;
    private CurrentUser manager;

    @BeforeEach
    void setUp() {
        staff = mock(StaffService.class);
        branches = mock(BranchLookupService.class);
        // 2026-12-02 10:00 giờ Việt Nam = 03:00 UTC
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-02T03:00:00Z"), ZoneOffset.UTC);
        resolver = new ReportScopeResolver(staff, branches, new VnTime(fixedClock));
        manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);

        when(staff.requireBranchId(10L)).thenReturn(1L);
        when(branches.listAll()).thenReturn(List.of(
            new BranchOptionRow(1L, "CN01", "Chi nhánh Bách Khoa", "ACTIVE")));
    }

    @Test
    @DisplayName("TC-F16.1.2-04a: biên kỳ báo cáo — from=to và 366 ngày đạt; 367 ngày, from>to, to sau hôm nay bị 422 đúng chữ")
    void periodBoundariesAndMessages() {
        ReportScope singleDay = resolver.resolve(manager, null, TODAY, TODAY);
        assertThat(singleDay.from()).isEqualTo(TODAY);
        assertThat(singleDay.to()).isEqualTo(TODAY);
        assertThat(singleDay.fromInstant()).isEqualTo(Instant.parse("2026-12-01T17:00:00Z").atOffset(ZoneOffset.UTC));
        assertThat(singleDay.toInstantExclusive()).isEqualTo(Instant.parse("2026-12-02T17:00:00Z").atOffset(ZoneOffset.UTC));

        // 02/12/2025 -> 02/12/2026 = 366 ngày (cả hai đầu) -> đạt
        ReportScope maxAllowed = resolver.resolve(manager, null, LocalDate.of(2025, 12, 2), TODAY);
        assertThat(maxAllowed.from()).isEqualTo(LocalDate.of(2025, 12, 2));
        assertThat(maxAllowed.to()).isEqualTo(TODAY);

        // 01/12/2025 -> 02/12/2026 = 367 ngày -> 422
        assertThatThrownBy(() -> resolver.resolve(manager, null, LocalDate.of(2025, 12, 1), TODAY))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Kỳ báo cáo tối đa 366 ngày.");

        // from > to -> 422
        assertThatThrownBy(() -> resolver.resolve(manager, null, LocalDate.of(2026, 11, 5), LocalDate.of(2026, 11, 1)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");

        // to > hôm nay -> 422
        assertThatThrownBy(() -> resolver.resolve(manager, null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Ngày kết thúc không được sau hôm nay.");
    }

    @Test
    @DisplayName("TC-F16.1.2-04c: vi phạm nhiều điều kiện kỳ cùng lúc trả thông báo theo đúng thứ tự BR-F16-02")
    void multipleViolationsFollowRuleOrder() {
        // Vi phạm cả (1) from > to và (2) to > hôm nay -> phải trả lỗi (1)
        assertThatThrownBy(() -> resolver.resolve(manager, null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 5)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Ngày bắt đầu phải trước hoặc bằng ngày kết thúc.");

        // Vi phạm cả (2) to > hôm nay và (3) kỳ > 366 ngày -> phải trả lỗi (2)
        assertThatThrownBy(() -> resolver.resolve(manager, null, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 5)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Ngày kết thúc không được sau hôm nay.");
    }

    @Test
    @DisplayName("TC-F18.8.1-01b: chủ chuỗi bỏ trống branchId nhận phạm vi CHAIN, branch rỗng và nhãn Toàn chuỗi")
    void ownerWithoutBranchIdResolvesChainScope() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        ReportScope chain = resolver.resolve(owner, null, LocalDate.of(2026, 11, 1), TODAY);

        assertThat(chain.scope()).isEqualTo(ReportScopeType.CHAIN);
        assertThat(chain.isChain()).isTrue();
        assertThat(chain.branch()).isNull();
        assertThat(chain.branchId()).isNull();
        assertThat(chain.displayBranchName()).isEqualTo("Toàn chuỗi");
        assertThat(chain.displayBranchCode()).isEqualTo("toan-chuoi");
        assertThat(chain.header().scope()).isEqualTo(ReportScopeType.CHAIN);
        assertThat(chain.header().branch()).isNull();
    }

    @Test
    @DisplayName("TC-F18.8.1-04b: hàm định dạng tên/mã chi nhánh cho file xuất trả Toàn chuỗi khi branch rỗng")
    void displayBranchHelpersReturnChainLabelWhenNull() {
        assertThat(ReportScopeResolver.displayBranchName(null)).isEqualTo("Toàn chuỗi");
        assertThat(ReportScopeResolver.displayBranchCode(null)).isEqualTo("toan-chuoi");

        ReportBranchDto cn01 = new ReportBranchDto(1L, "CN01", "Chi nhánh Bách Khoa");
        assertThat(ReportScopeResolver.displayBranchName(cn01)).isEqualTo("Chi nhánh Bách Khoa");
        assertThat(ReportScopeResolver.displayBranchCode(cn01)).isEqualTo("CN01");
    }

    @Test
    @DisplayName("TC-F18.8.1-05b: quản lý không có phạm vi toàn chuỗi dù bỏ trống hoặc gửi branchId khác")
    void managerAlwaysLockedToOwnBranch() {
        ReportScope withoutParam = resolver.resolve(manager, null, TODAY, TODAY);
        ReportScope withOtherBranch = resolver.resolve(manager, 99L, TODAY, TODAY);

        assertThat(withoutParam.scope()).isEqualTo(ReportScopeType.BRANCH);
        assertThat(withoutParam.branchId()).isEqualTo(1L);
        assertThat(withOtherBranch.scope()).isEqualTo(ReportScopeType.BRANCH);
        assertThat(withOtherBranch.branchId()).isEqualTo(1L);
    }
}
