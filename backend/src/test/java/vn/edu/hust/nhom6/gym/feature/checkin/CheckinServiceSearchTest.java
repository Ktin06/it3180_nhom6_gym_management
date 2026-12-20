package vn.edu.hust.nhom6.gym.feature.checkin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchAccessService;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.checkin.dto.MemberSearchDto;
import vn.edu.hust.nhom6.gym.feature.checkin.repository.CheckinLookupRepository;
import vn.edu.hust.nhom6.gym.feature.checkin.repository.CheckinLookupRepository.MemberRow;
import vn.edu.hust.nhom6.gym.feature.checkin.repository.CheckinLookupRepository.MembershipRow;
import vn.edu.hust.nhom6.gym.feature.checkin.repository.CheckinRepository;
import vn.edu.hust.nhom6.gym.feature.checkin.service.CheckinService;
import vn.edu.hust.nhom6.gym.feature.groupclass.service.ClassBookingService;
import vn.edu.hust.nhom6.gym.feature.member.entity.MemberStatus;
import vn.edu.hust.nhom6.gym.feature.member.service.MemberService;
import vn.edu.hust.nhom6.gym.feature.membership.entity.MembershipStatus;
import vn.edu.hust.nhom6.gym.feature.membership.service.MembershipService;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Kiểm thử đơn vị tra cứu hội viên chi nhánh khác ở F4: tên chi nhánh gốc ({@code homeBranchName}) chỉ có khi hội
 * viên thuộc chi nhánh khác đang dùng gói toàn chuỗi (US-F18.7.2, BR-F18-07).
 */
class CheckinServiceSearchTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    CheckinRepository checkins;
    CheckinLookupRepository lookup;
    StaffService staff;
    BranchAccessService branchAccess;
    VnTime time;
    CheckinService service;

    @BeforeEach
    void setUp() {
        checkins = mock(CheckinRepository.class);
        lookup = mock(CheckinLookupRepository.class);
        staff = mock(StaffService.class);
        branchAccess = mock(BranchAccessService.class);
        time = new VnTime(Clock.fixed(Instant.parse("2026-11-20T02:00:00Z"), VnTime.ZONE));
        service = new CheckinService(
            checkins,
            lookup,
            mock(MemberService.class),
            mock(MembershipService.class),
            mock(ClassBookingService.class),
            staff,
            mock(BranchLookupService.class),
            branchAccess,
            time,
            mock(ApplicationEventPublisher.class));
    }

    @Test
    @DisplayName("TC-F18.7.2-01c: Tra cứu hội viên chi nhánh khác có homeBranchName trong JSON; cùng chi nhánh bỏ trường này")
    void searchPopulatesHomeBranchNameOnlyWhenVisiting() {
        Long memberId = 10L;
        MemberRow member = new MemberRow(memberId, "HV000101", "Nguyễn Văn An", "0901234567", "MALE",
            MemberStatus.ACTIVE, 1L, "Chi nhánh Bách Khoa");
        MembershipRow chainPkg = new MembershipRow(100L, "Toàn chuỗi 1 tháng", PackageType.TIME, null,
            MembershipStatus.ACTIVE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, null);
        MembershipRow homePkg = new MembershipRow(101L, "Riêng CN01", PackageType.TIME, 1L,
            MembershipStatus.ACTIVE, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, null);

        LocalDate today = time.today();
        when(lookup.findMemberIdByCode("HV000101")).thenReturn(Optional.of(memberId));
        when(lookup.findMember(memberId)).thenReturn(Optional.of(member));
        when(lookup.findMemberships(memberId)).thenReturn(List.of(chainPkg, homePkg));
        when(lookup.hasAvatar(memberId)).thenReturn(true);
        when(branchAccess.canServeVisitingMemberAt(memberId, 2L)).thenReturn(true);

        // Lễ tân CN02 tìm hội viên CN01: trả homeBranchName và chỉ giữ gói toàn chuỗi
        when(staff.requireBranchId(20L)).thenReturn(2L);
        when(checkins.existsOpen(memberId, 2L, today)).thenReturn(false);
        when(lookup.findUpcomingClass(memberId, 2L, time.now().minusMinutes(15), time.dayEnd(today)))
            .thenReturn(Optional.empty());

        MemberSearchDto visitingResult = service.search(new CurrentUser(20L, UserRole.RECEPTIONIST), "HV000101");
        assertThat(visitingResult.homeBranchName()).isEqualTo("Chi nhánh Bách Khoa");
        assertThat(visitingResult.memberships()).extracting(MemberSearchDto.HeldPackage::id).containsExactly(100L);
        assertThat(JSON.writeValueAsString(visitingResult))
            .contains("\"homeBranchName\":\"Chi nhánh Bách Khoa\"");

        // Lễ tân CN01 tìm hội viên cùng chi nhánh CN01: homeBranchName null và không có trong JSON
        when(staff.requireBranchId(10L)).thenReturn(1L);
        when(checkins.existsOpen(memberId, 1L, today)).thenReturn(false);
        when(lookup.findUpcomingClass(memberId, 1L, time.now().minusMinutes(15), time.dayEnd(today)))
            .thenReturn(Optional.empty());

        MemberSearchDto homeResult = service.search(new CurrentUser(10L, UserRole.RECEPTIONIST), "HV000101");
        assertThat(homeResult.homeBranchName()).isNull();
        assertThat(homeResult.memberships()).extracting(MemberSearchDto.HeldPackage::id).containsExactly(100L, 101L);
        assertThat(JSON.writeValueAsString(homeResult)).doesNotContain("homeBranchName");
    }
}
