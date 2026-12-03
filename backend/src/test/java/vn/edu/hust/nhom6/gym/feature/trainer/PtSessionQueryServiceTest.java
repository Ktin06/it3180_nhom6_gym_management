package vn.edu.hust.nhom6.gym.feature.trainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.member.entity.Member;
import vn.edu.hust.nhom6.gym.feature.member.service.MemberService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.PtSessionListItemDto;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.TrainerOptionDto;
import vn.edu.hust.nhom6.gym.feature.trainer.repository.PtSessionQueryRepository;
import vn.edu.hust.nhom6.gym.feature.trainer.service.PtSessionQueryService;

/** Kiểm thử đơn vị cho {@link PtSessionQueryService} (S3-44a #347): phân quyền, phạm vi chi nhánh, biên giờ Việt Nam. */
class PtSessionQueryServiceTest {

    PtSessionQueryRepository queries;
    MemberService members;
    StaffService staffService;
    MutableClock clock;
    VnTime vnTime;
    PtSessionQueryService service;

    @BeforeEach
    void setUp() {
        queries = mock(PtSessionQueryRepository.class);
        members = mock(MemberService.class);
        staffService = mock(StaffService.class);
        clock = new MutableClock(Instant.now());
        clock.setVn(LocalDateTime.of(2026, 11, 4, 0, 0));
        vnTime = new VnTime(clock);
        service = new PtSessionQueryService(queries, members, staffService, vnTime);
    }

    private static Member memberWith(Long id, Long homeBranchId) {
        Member m = mock(Member.class);
        when(m.getId()).thenReturn(id);
        when(m.getHomeBranchId()).thenReturn(homeBranchId);
        return m;
    }

    @Test
    @DisplayName("S3: listActiveTrainers của MEMBER mặc định dùng homeBranchId và cho phép truyền branchId")
    void memberTrainerBranchResolution() {
        CurrentUser me = new CurrentUser(10L, UserRole.MEMBER);
        Member m = memberWith(100L, 1L);
        when(members.requireByUserId(10L)).thenReturn(m);
        List<TrainerOptionDto> expected = List.of(new TrainerOptionDto(5L, "PT001", "Hòa", "Gym", 1L));
        when(queries.findActiveTrainers(1L)).thenReturn(expected);

        assertThat(service.listActiveTrainers(me, null)).isEqualTo(expected);
        verify(queries).findActiveTrainers(1L);

        service.listActiveTrainers(me, 2L);
        verify(queries).findActiveTrainers(2L);
    }

    @Test
    @DisplayName("S3: listActiveTrainers của BRANCH_MANAGER luôn bỏ qua branchId gửi lên, chỉ dùng chi nhánh mình")
    void managerIgnoresRequestedBranchId() {
        CurrentUser manager = new CurrentUser(20L, UserRole.BRANCH_MANAGER);
        when(staffService.requireBranchId(20L)).thenReturn(1L);

        service.listActiveTrainers(manager, 2L);

        verify(queries).findActiveTrainers(1L);
    }

    @Test
    @DisplayName("S3: listActiveTrainers của SUPER_ADMIN nhận null hoặc branchId cụ thể; RECEPTIONIST/TRAINER bị 403")
    void superAdminAndForbiddenRolesForTrainers() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        service.listActiveTrainers(owner, null);
        verify(queries).findActiveTrainers(null);

        service.listActiveTrainers(owner, 2L);
        verify(queries).findActiveTrainers(2L);

        assertThatThrownBy(() -> service.listActiveTrainers(new CurrentUser(30L, UserRole.RECEPTIONIST), null))
            .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.listActiveTrainers(new CurrentUser(40L, UserRole.TRAINER), null))
            .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("S5: listMyPtSessions chuyển ngày Việt Nam sang khoảng nửa mở UTC và chặn from > to")
    void myPtSessionsConvertsVnDateRange() {
        CurrentUser me = new CurrentUser(10L, UserRole.MEMBER);
        Member m = memberWith(100L, 1L);
        when(members.requireByUserId(10L)).thenReturn(m);
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 5);
        when(queries.findMemberPtSessions(100L, null, vnTime.dayStart(from), vnTime.dayEnd(to)))
            .thenReturn(List.of());

        List<PtSessionListItemDto> result = service.listMyPtSessions(me, from, to);

        assertThat(result).isEmpty();
        verify(queries).findMemberPtSessions(100L, null, vnTime.dayStart(from), vnTime.dayEnd(to));

        assertThatThrownBy(() -> service.listMyPtSessions(me, LocalDate.of(2026, 11, 6), LocalDate.of(2026, 11, 5)))
            .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    @DisplayName("S3: listMemberPtSessions kiểm tra hội viên thuộc chi nhánh nhân viên trước khi truy vấn")
    void memberPtSessionsRequiresStaffScope() {
        CurrentUser receptionist = new CurrentUser(30L, UserRole.RECEPTIONIST);
        when(staffService.requireBranchId(30L)).thenReturn(1L);
        when(members.requireInStaffScope(receptionist, 99L)).thenThrow(new NotFoundException("Không tìm thấy hội viên."));

        assertThatThrownBy(() -> service.listMemberPtSessions(receptionist, 99L, null, null))
            .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(queries);

        Member m = memberWith(100L, 1L);
        when(members.requireInStaffScope(receptionist, 100L)).thenReturn(m);
        service.listMemberPtSessions(receptionist, 100L, null, null);
        verify(queries).findMemberPtSessions(100L, 1L, null, null);
    }

    @Test
    @DisplayName("BR-F9.19: listOverdueUnconfirmed dùng mốc 00:00 hôm nay giờ Việt Nam (start_at < dayStart(today))")
    void overdueUsesVnMidnightThreshold() {
        CurrentUser manager = new CurrentUser(20L, UserRole.BRANCH_MANAGER);
        when(staffService.requireBranchId(20L)).thenReturn(1L);

        service.listOverdueUnconfirmed(manager);

        verify(queries).findOverdueUnconfirmed(1L, vnTime.dayStart(LocalDate.of(2026, 11, 4)));
    }
}
