package vn.edu.hust.nhom6.gym.feature.branch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.groups.Default;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchDto;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchOpenItemsDto;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchRequest;
import vn.edu.hust.nhom6.gym.feature.branch.entity.Branch;
import vn.edu.hust.nhom6.gym.feature.branch.entity.BranchStatus;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchOpenItemsRepository;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchRepository;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchService;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/** Kiểm thử đơn vị cho {@link BranchService} và ràng buộc {@link BranchRequest} (F18 S3-30). */
class BranchServiceUnitTest {

    BranchRepository branches;
    BranchOpenItemsRepository openItems;
    StaffService staffService;
    AuditLogService auditLogs;
    VnTime vnTime;
    BranchService service;
    Validator validator;

    @BeforeEach
    void setUp() {
        branches = mock(BranchRepository.class);
        openItems = mock(BranchOpenItemsRepository.class);
        staffService = mock(StaffService.class);
        auditLogs = mock(AuditLogService.class);
        vnTime = new VnTime(new MutableClock(Instant.parse("2026-12-05T03:00:00Z")));
        service = new BranchService(branches, openItems, staffService, auditLogs, vnTime);
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static Branch branch(Long id, String code, String name, BranchStatus status) {
        Branch b = Branch.create(code, name, "Địa chỉ", "0900000001",
            LocalTime.of(6, 0), LocalTime.of(22, 0), 100);
        ReflectionTestUtils.setField(b, "id", id);
        if (status == BranchStatus.INACTIVE) {
            b.deactivate();
        }
        return b;
    }

    @Test
    @DisplayName("BR-F18-04, BR-F18-05: list và detail của nhân viên chỉ trả chi nhánh mình, chi nhánh khác ném 404")
    void listAndDetailBranchScoping() {
        Branch cn01 = branch(1L, "CN01", "Bách Khoa", BranchStatus.ACTIVE);
        Branch cn02 = branch(2L, "CN02", "Cầu Giấy", BranchStatus.ACTIVE);
        when(branches.findAllByOrderByCodeAsc()).thenReturn(List.of(cn01, cn02));
        when(branches.findById(2L)).thenReturn(Optional.of(cn02));
        when(staffService.requireBranchId(10L)).thenReturn(2L);

        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        assertThat(service.list(owner, null)).hasSize(2);
        assertThat(service.list(owner, null).getFirst().isDefault()).isTrue();

        CurrentUser staff = new CurrentUser(10L, UserRole.RECEPTIONIST);
        List<BranchDto> staffList = service.list(staff, BranchStatus.INACTIVE);
        assertThat(staffList).extracting(BranchDto::code).containsExactly("CN02");

        assertThatThrownBy(() -> service.detail(staff, 1L)).isInstanceOf(NotFoundException.class);
        assertThat(service.detail(staff, 2L).code()).isEqualTo("CN02");
    }

    @Test
    @DisplayName("BR-F18-01, BR-F18-13: create chuẩn hóa phone/name, chặn trùng mã 409, ghi audit CREATE")
    void createValidatesDuplicateAndAudits() {
        when(branches.existsByCode("CN03")).thenReturn(false);
        when(branches.saveAndFlush(any(Branch.class))).thenAnswer(inv -> {
            Branch saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 3L);
            return saved;
        });

        BranchDto dto = service.create(new BranchRequest("CN03", "  Mỹ Đình  ", " ", "+84 912 345 678",
            LocalTime.of(6, 0), LocalTime.of(22, 0), 120));

        assertThat(dto.id()).isEqualTo(3L);
        assertThat(dto.name()).isEqualTo("Mỹ Đình");
        assertThat(dto.address()).isNull();
        assertThat(dto.phone()).isEqualTo("0912345678");
        assertThat(dto.openTime()).isEqualTo("06:00");
        assertThat(dto.closeTime()).isEqualTo("22:00");
        verify(auditLogs).record(eq(AuditLogService.CREATE), eq("branches"), eq(3L), eq(3L), isNull(), any(Map.class));

        when(branches.existsByCode("CN03")).thenReturn(true);
        assertThatThrownBy(() -> service.create(new BranchRequest("CN03", "Trùng", null, null,
            LocalTime.of(6, 0), LocalTime.of(22, 0), null)))
            .isInstanceOf(ConflictException.class)
            .hasMessage("Mã chi nhánh 'CN03' đã tồn tại.");
    }

    @Test
    @DisplayName("BR-F18-01, BR-F18-13: update bỏ qua code, chỉ ghi audit khi có trường thay đổi")
    void updateIgnoresCodeAndSkipsAuditWhenUnchanged() {
        Branch cn02 = branch(2L, "CN02", "Cầu Giấy", BranchStatus.ACTIVE);
        when(branches.findForUpdate(2L)).thenReturn(Optional.of(cn02));
        when(branches.saveAndFlush(any(Branch.class))).thenAnswer(inv -> inv.getArgument(0));

        // Không đổi gì -> không ghi audit
        service.update(2L, new BranchRequest("CN99", "Cầu Giấy", "Địa chỉ", "0900000001",
            LocalTime.of(6, 0), LocalTime.of(22, 0), 100));
        verify(auditLogs, never()).record(any(), any(), any(), any(), any(), any());

        // Đổi tên và giờ đóng -> ghi audit đúng 2 trường thay đổi
        BranchDto updated = service.update(2L, new BranchRequest("CN99", "Cầu Giấy 2", "Địa chỉ", "0900000001",
            LocalTime.of(6, 0), LocalTime.of(23, 0), 100));
        assertThat(updated.code()).isEqualTo("CN02");
        assertThat(updated.closeTime()).isEqualTo("23:00");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> oldCap = ArgumentCaptor.forClass(Map.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> newCap = ArgumentCaptor.forClass(Map.class);
        verify(auditLogs).record(eq(AuditLogService.UPDATE), eq("branches"), eq(2L), eq(2L), oldCap.capture(),
            newCap.capture());
        assertThat(oldCap.getValue()).containsOnlyKeys("name", "closeTime");
        assertThat(newCap.getValue()).containsEntry("name", "Cầu Giấy 2").containsEntry("closeTime", "23:00");
    }

    @Test
    @DisplayName("BR-F18-02, BR-F18-03: chặn ngừng CN01, chặn chuyển trạng thái trùng, openItems kiểm tồn tại 404")
    void statusGuardsAndOpenItems() {
        Branch cn01 = branch(1L, "CN01", "Bách Khoa", BranchStatus.ACTIVE);
        Branch cn02 = branch(2L, "CN02", "Cầu Giấy", BranchStatus.ACTIVE);
        when(branches.findForUpdate(1L)).thenReturn(Optional.of(cn01));
        when(branches.findForUpdate(2L)).thenReturn(Optional.of(cn02));
        when(branches.saveAndFlush(any(Branch.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> service.deactivate(1L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Không thể ngừng chi nhánh mặc định");

        assertThatThrownBy(() -> service.activate(2L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Chi nhánh đang hoạt động.");

        BranchDto deactivated = service.deactivate(2L);
        assertThat(deactivated.status()).isEqualTo(BranchStatus.INACTIVE);
        assertThatThrownBy(() -> service.deactivate(2L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Chi nhánh đã ngừng hoạt động.");

        BranchDto reactivated = service.activate(2L);
        assertThat(reactivated.status()).isEqualTo(BranchStatus.ACTIVE);

        when(branches.existsById(99L)).thenReturn(false);
        assertThatThrownBy(() -> service.openItems(99L)).isInstanceOf(NotFoundException.class);

        when(branches.existsById(2L)).thenReturn(true);
        BranchOpenItemsDto expected = new BranchOpenItemsDto(2L, 3, 2, 1, 0, 1);
        when(openItems.count(eq(2L), any())).thenReturn(expected);
        assertThat(service.openItems(2L)).isEqualTo(expected);
    }

    @Test
    @DisplayName("BR-F18-01, S5: Bean Validation kiểm mã chi nhánh ở OnCreate, bỏ qua code ở Default (PUT), kiểm closeTime > openTime và capacity > 0")
    void requestValidationRules() {
        BranchRequest badCode = new BranchRequest("cn-2", "Tên", null, null,
            LocalTime.of(6, 0), LocalTime.of(22, 0), 10);
        assertThat(validator.validate(badCode, BranchRequest.OnCreate.class)).isNotEmpty();
        assertThat(validator.validate(badCode, Default.class)).isEmpty();

        BranchRequest equalHours = new BranchRequest("CN05", "Tên", null, null,
            LocalTime.of(8, 0), LocalTime.of(8, 0), 10);
        assertThat(validator.validate(equalHours, BranchRequest.OnCreate.class)).isNotEmpty();

        BranchRequest zeroCapacity = new BranchRequest("CN05", "Tên", null, null,
            LocalTime.of(6, 0), LocalTime.of(6, 1), 0);
        assertThat(validator.validate(zeroCapacity, BranchRequest.OnCreate.class)).isNotEmpty();

        BranchRequest boundaryValid = new BranchRequest("CN05", "Tên", null, null,
            LocalTime.of(6, 0), LocalTime.of(6, 1), 1);
        assertThat(validator.validate(boundaryValid, BranchRequest.OnCreate.class)).isEmpty();
    }

    @Test
    @DisplayName("Contract mục 1: BranchDto tuần tự hóa đúng tên trường isDefault và định dạng giờ HH:mm")
    void branchDtoSerializesIsDefaultAndHours() {
        Branch cn01 = branch(1L, "CN01", "Bách Khoa", BranchStatus.ACTIVE);
        String json = JsonMapper.builder().build().writeValueAsString(BranchDto.of(cn01));
        assertThat(json)
            .contains("\"isDefault\":true")
            .contains("\"openTime\":\"06:00\"")
            .contains("\"closeTime\":\"22:00\"")
            .contains("\"status\":\"ACTIVE\"");
    }
}
