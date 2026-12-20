package vn.edu.hust.nhom6.gym.feature.member;

import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import jakarta.validation.Validator;
import vn.edu.hust.nhom6.gym.common.exception.*;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.member.dto.*;
import vn.edu.hust.nhom6.gym.feature.member.entity.*;
import vn.edu.hust.nhom6.gym.feature.member.mapper.MemberMapper;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberRepository;
import vn.edu.hust.nhom6.gym.feature.member.repository.MemberAvatarRepository;
import vn.edu.hust.nhom6.gym.feature.member.service.*;
import vn.edu.hust.nhom6.gym.feature.auth.service.AccountService;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchAccessService;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;
import vn.edu.hust.nhom6.gym.feature.trainer.service.TrainerStudentAccess;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {
    @Mock MemberRepository repository;
    @Mock MemberAvatarRepository avatars;
    @Mock AccountService accounts;
    @Mock StaffService staff;
    @Mock BranchLookupService branches;
    @Mock BranchAccessService branchAccess;
    @Mock TrainerStudentAccess trainerAccess;
    @Mock MemberPhoneLookup phoneLookup;
    @Mock Validator validator;
    MemberService service;
    final CurrentUser receptionist = new CurrentUser(10L, UserRole.RECEPTIONIST);
    final CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);

    @BeforeEach
    void setUp() {
        service = new MemberService(repository, avatars, accounts, staff, branches, branchAccess,
            trainerAccess, phoneLookup, new MemberMapper(), validator);
    }

    @Test
    @DisplayName("TC-F2.1.1-01e: tạo hồ sơ lấy chi nhánh nhân viên và chuẩn hóa SĐT")
    void createsWithStaffBranchAndNormalizedPhone() {
        when(staff.requireBranchId(10L)).thenReturn(7L);
        when(repository.nextMemberCode()).thenReturn(123L);
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        var result = service.create(receptionist, new CreateMemberRequest("  Nguyễn An  ", "+84 912 345 678", null, null));
        assertThat(result.memberCode()).isEqualTo("HV000123");
        assertThat(result.homeBranchId()).isEqualTo(7L);
        assertThat(result.phone()).isEqualTo("0912345678");
        assertThat(result.fullName()).isEqualTo("Nguyễn An");
        assertThat(result.userId()).isNull();
        verify(branches, never()).defaultBranchId();
    }

    @Test
    @DisplayName("TC-F2.1.1-02f: trùng SĐT khi tạo tại quầy không tiêu tốn sequence và báo kèm mã hội viên")
    void duplicatePhoneDoesNotConsumeSequence() {
        when(staff.requireBranchId(10L)).thenReturn(7L);
        Member existing = new Member();
        existing.setMemberCode("HV000042");
        when(repository.findByPhone("0912345678")).thenReturn(Optional.of(existing));
        assertThatThrownBy(() -> service.create(receptionist,
            new CreateMemberRequest("An", "0912345678", null, null)))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Số điện thoại này đã được đăng ký cho hội viên HV000042.");
        verify(repository, never()).nextMemberCode();
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("TC-F1.1.1-02c: trùng SĐT khi tự đăng ký trả thông báo SRS F1 và không lộ mã hội viên")
    void selfRegisterDuplicatePhoneDoesNotLeakMemberCode() {
        when(repository.existsByPhone("0912345678")).thenReturn(true);
        assertThatThrownBy(() -> service.registerMemberProfile(99L, "An", "0912345678", null, null))
            .isInstanceOf(ConflictException.class)
            .hasMessage(MemberService.PHONE_HAS_PROFILE)
            .hasMessageNotContaining("HV");
    }

    @Test
    @DisplayName("TC-F2.1.1-02g: trùng SĐT đồng thời khi tạo tại quầy trả 409 kèm mã hội viên nếu tra được")
    void concurrentDuplicatePhoneStillGetsFrontDeskGuidance() {
        when(staff.requireBranchId(10L)).thenReturn(7L);
        when(repository.findByPhone("0912345678")).thenReturn(Optional.empty());
        when(phoneLookup.findMemberCodeByPhone("0912345678")).thenReturn(Optional.of("HV000099"));
        when(repository.nextMemberCode()).thenReturn(1L);
        when(repository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("lỗi",
            new RuntimeException("duplicate key value violates unique constraint \"uq_members_phone\"")));
        assertThatThrownBy(() -> service.create(receptionist,
            new CreateMemberRequest("An", "0912345678", null, null)))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Số điện thoại này đã được đăng ký cho hội viên HV000099.");
    }

    @Test
    @DisplayName("BR-F2-06: vi phạm ràng buộc khác không báo nhầm thành trùng SĐT")
    void otherConstraintViolationsAreNotReportedAsDuplicatePhone() {
        when(staff.requireBranchId(10L)).thenReturn(7L);
        when(repository.nextMemberCode()).thenReturn(1L);
        var failure = new DataIntegrityViolationException("lỗi", new RuntimeException("violates uq_members_member_code"));
        when(repository.saveAndFlush(any())).thenThrow(failure);
        assertThatThrownBy(() -> service.create(receptionist,
            new CreateMemberRequest("An", "0912345678", null, null))).isSameAs(failure);
    }

    @Test
    @DisplayName("BR-F2-05: hết dải 6 chữ số mã hội viên bị từ chối, không cắt mã")
    void exhaustedSequenceDoesNotTruncateCode() {
        when(staff.requireBranchId(10L)).thenReturn(7L);
        when(repository.nextMemberCode()).thenReturn(1000000L);
        assertThatThrownBy(() -> service.create(receptionist,
            new CreateMemberRequest("An", "0912345678", null, null))).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("TC-F2.4.1-02f: cập nhật hồ sơ chi nhánh khác trả 404 và không tác động tài khoản")
    void outsideBranchIsNotFoundAndDoesNotModifyAccount() {
        Member member = new Member();
        member.setHomeBranchId(8L);
        when(repository.findForUpdate(1L)).thenReturn(Optional.of(member));
        when(staff.requireBranchId(10L)).thenReturn(7L);
        assertThatThrownBy(() -> service.update(receptionist, 1L,
            new UpdateMemberRequest("An", "0912345678", null, null, MemberStatus.INACTIVE)))
            .isInstanceOf(NotFoundException.class);
        verify(accounts, never()).disableAccount(any());
    }

    @Test
    @DisplayName("TC-F2.3.1-03c: hội viên xem hồ sơ người khác trả 404")
    void memberCannotReadSomeoneElse() {
        Member member = new Member();
        member.setUserId(99L);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(member));
        assertThatThrownBy(() -> service.detail(new CurrentUser(3L, UserRole.MEMBER), 1L))
            .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(accounts, staff, branches);
    }

    @Test
    @DisplayName("TC-F2.4.1-03g: lỗi chuyển trạng thái tài khoản không làm đổi dữ liệu hồ sơ")
    void failedAccountTransitionDoesNotMutateNamePhoneOrStatus() {
        Member member = linkedMember();
        when(repository.findForUpdate(1L)).thenReturn(Optional.of(member));
        when(staff.requireBranchId(10L)).thenReturn(7L);
        var failure = new NotFoundException("Không tìm thấy tài khoản liên kết.");
        doThrow(failure).when(accounts).disableAccount(42L);

        assertThatThrownBy(() -> service.update(receptionist, 1L,
            new UpdateMemberRequest("Tên mới", "0912345699", null, null, MemberStatus.INACTIVE)))
            .isSameAs(failure);

        assertThat(member.getFullName()).isEqualTo("Tên cũ");
        assertThat(member.getPhone()).isEqualTo("0912345601");
        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("TC-F2.4.1-01d: sửa thông tin không đổi trạng thái không gọi khóa hoặc mở tài khoản")
    void editingProfileWithoutStatusTransitionDoesNotDisableOrActivateAccount() {
        Member member = linkedMember();
        when(repository.findForUpdate(1L)).thenReturn(Optional.of(member));
        when(staff.requireBranchId(10L)).thenReturn(7L);
        when(accounts.getEmailsByUserIds(Set.of(42L))).thenReturn(Map.of(42L, "member@example.com"));

        var result = service.update(receptionist, 1L,
            new UpdateMemberRequest("Tên mới", "0912345699", null, null, MemberStatus.ACTIVE));

        assertThat(result.fullName()).isEqualTo("Tên mới");
        assertThat(result.phone()).isEqualTo("0912345699");
        assertThat(result.email()).isEqualTo("member@example.com");
        verify(accounts, never()).disableAccount(any());
        verify(accounts, never()).activateAccountIfDisabled(any());
    }

    @Test
    @DisplayName("Nền tảng: tài khoản đã gắn hồ sơ thì lấy được hồ sơ của chính mình")
    void requireByUserIdReturnsLinkedProfile() {
        Member member = linkedMember();
        when(repository.findByUserIdAndDeletedAtIsNull(42L)).thenReturn(Optional.of(member));

        assertThat(service.requireByUserId(42L)).isSameAs(member);
    }

    @Test
    @DisplayName("Nền tảng: tài khoản chưa gắn hồ sơ hội viên thì 403")
    void requireByUserIdWithoutProfileIsForbidden() {
        when(repository.findByUserIdAndDeletedAtIsNull(43L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireByUserId(43L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("TC-F2.2.1-01d: gắn tài khoản mới vào hồ sơ ACTIVE chưa có user_id trong cùng giao dịch")
    void linkAccountAttachesNewUserToActiveUnlinkedMember() {
        Member member = new Member();
        org.springframework.test.util.ReflectionTestUtils.setField(member, "id", 5L);
        member.setHomeBranchId(7L);
        member.setStatus(MemberStatus.ACTIVE);
        member.setUserId(null);

        when(repository.findForUpdate(5L)).thenReturn(Optional.of(member));
        when(staff.requireBranchId(10L)).thenReturn(7L);
        when(accounts.createMemberAccount("member.new@example.com")).thenReturn(55L);
        when(repository.saveAndFlush(member)).thenReturn(member);

        CreateMemberAccountResponse res = service.linkAccount(receptionist, 5L, " Member.New@Example.com ");

        assertThat(res.memberId()).isEqualTo(5L);
        assertThat(res.userId()).isEqualTo(55L);
        assertThat(res.email()).isEqualTo("member.new@example.com");
        assertThat(member.getUserId()).isEqualTo(55L);
        verify(repository).saveAndFlush(member);
    }

    @Test
    @DisplayName("TC-F2.2.1-05c: hồ sơ INACTIVE bị từ chối 422 và không gọi tạo tài khoản")
    void linkAccountRejectsInactiveMemberWith422() {
        Member member = new Member();
        member.setHomeBranchId(7L);
        member.setStatus(MemberStatus.INACTIVE);
        member.setUserId(null);

        when(repository.findForUpdate(6L)).thenReturn(Optional.of(member));
        when(staff.requireBranchId(10L)).thenReturn(7L);

        assertThatThrownBy(() -> service.linkAccount(receptionist, 6L, "inactive@example.com"))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage(MemberService.INACTIVE_MEMBER_CANNOT_CREATE_ACCOUNT);
        verify(accounts, never()).createMemberAccount(any());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("TC-F2.2.1-03c: hồ sơ đã có user_id bị từ chối 409 và không gọi tạo tài khoản")
    void linkAccountRejectsAlreadyLinkedMemberWith409() {
        Member member = linkedMember();
        when(repository.findForUpdate(7L)).thenReturn(Optional.of(member));
        when(staff.requireBranchId(10L)).thenReturn(7L);

        assertThatThrownBy(() -> service.linkAccount(receptionist, 7L, "another@example.com"))
            .isInstanceOf(ConflictException.class)
            .hasMessage(MemberService.MEMBER_ALREADY_HAS_ACCOUNT);
        verify(accounts, never()).createMemberAccount(any());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("TC-F18.7.2-04b: requireServableForCheckin mở cho hội viên chi nhánh khác có gói toàn chuỗi; detail/update vẫn 404")
    void requireServableForCheckinAllowsVisitingMemberOnly() {
        Member visiting = new Member();
        org.springframework.test.util.ReflectionTestUtils.setField(visiting, "id", 88L);
        visiting.setHomeBranchId(1L);
        when(repository.findByIdAndDeletedAtIsNull(88L)).thenReturn(Optional.of(visiting));
        when(staff.requireBranchId(10L)).thenReturn(2L);
        when(branchAccess.canServeVisitingMemberAt(88L, 2L)).thenReturn(true);

        assertThat(service.requireServableForCheckin(receptionist, 88L)).isSameAs(visiting);
        assertThatThrownBy(() -> service.detail(receptionist, 88L))
            .isInstanceOf(NotFoundException.class);

        when(branchAccess.canServeVisitingMemberAt(88L, 2L)).thenReturn(false);
        assertThatThrownBy(() -> service.requireServableForCheckin(receptionist, 88L))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("TC-F18.5.1-03c: chủ chuỗi lọc danh sách hội viên theo branchId không tồn tại trả 404; nhân viên bỏ qua branchId")
    @SuppressWarnings("unchecked")
    void searchBranchFilterForOwnerAndStaff() {
        when(branches.exists(999L)).thenReturn(false);
        assertThatThrownBy(() -> service.search(owner, null, null, 999L, 0, 20))
            .isInstanceOf(NotFoundException.class)
            .hasMessage("Không tìm thấy chi nhánh.");

        when(branches.exists(2L)).thenReturn(true);
        when(repository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
        assertThat(service.search(owner, null, null, 2L, 0, 20).content()).isEmpty();

        when(staff.requireBranchId(10L)).thenReturn(2L);
        assertThat(service.search(receptionist, null, null, 999L, 0, 20).content()).isEmpty();
        verify(branches, never()).exists(1L);
    }

    private Member linkedMember() {
        Member member = new Member();
        member.setUserId(42L);
        member.setHomeBranchId(7L);
        member.setFullName("Tên cũ");
        member.setPhone("0912345601");
        return member;
    }
}
