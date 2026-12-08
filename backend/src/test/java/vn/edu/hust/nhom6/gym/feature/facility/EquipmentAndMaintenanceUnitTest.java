package vn.edu.hust.nhom6.gym.feature.facility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.MutableClock;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.facility.dto.BreakdownRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.CompleteRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentUpdateRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.MaintenanceLogDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.PlanMaintenanceRequest;
import vn.edu.hust.nhom6.gym.feature.facility.entity.Equipment;
import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceLog;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;
import vn.edu.hust.nhom6.gym.feature.facility.repository.EquipmentQueryRepository;
import vn.edu.hust.nhom6.gym.feature.facility.repository.EquipmentRepository;
import vn.edu.hust.nhom6.gym.feature.facility.repository.MaintenanceLogRepository;
import vn.edu.hust.nhom6.gym.feature.facility.service.EquipmentService;
import vn.edu.hust.nhom6.gym.feature.facility.service.FacilityScope;
import vn.edu.hust.nhom6.gym.feature.facility.service.MaintenanceService;

/** Kiểm thử đơn vị cho {@link EquipmentService}, {@link MaintenanceService} và DTO validation (F11 S3-32b). */
class EquipmentAndMaintenanceUnitTest {

    EquipmentRepository equipmentRepo;
    MaintenanceLogRepository logRepo;
    EquipmentQueryRepository query;
    FacilityScope scope;
    BranchLookupService branchLookup;
    AuditLogService auditLogs;
    VnTime vnTime;
    EquipmentService equipmentService;
    MaintenanceService maintenanceService;
    Validator validator;

    @BeforeEach
    void setUp() {
        equipmentRepo = mock(EquipmentRepository.class);
        logRepo = mock(MaintenanceLogRepository.class);
        query = mock(EquipmentQueryRepository.class);
        scope = mock(FacilityScope.class);
        branchLookup = mock(BranchLookupService.class);
        auditLogs = mock(AuditLogService.class);
        // 2026-12-05 10:00 giờ Việt Nam
        vnTime = new VnTime(new MutableClock(Instant.parse("2026-12-05T03:00:00Z")));
        equipmentService = new EquipmentService(equipmentRepo, logRepo, query, scope, branchLookup, auditLogs, vnTime);
        maintenanceService = new MaintenanceService(equipmentRepo, logRepo, query, scope, vnTime);
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static Equipment eqEntity(Long id, Long branchId, Long roomId, EquipmentStatus status) {
        Equipment eq = Equipment.create(branchId, roomId, "TB-" + id, "Máy " + id, "Cardio", LocalDate.of(2026, 1, 1));
        ReflectionTestUtils.setField(eq, "id", id);
        if (status == EquipmentStatus.BROKEN) {
            eq.markBroken();
        } else if (status == EquipmentStatus.MAINTENANCE) {
            eq.markMaintenance();
        } else if (status == EquipmentStatus.RETIRED) {
            eq.retire();
        }
        return eq;
    }

    @Test
    @DisplayName("EquipmentService: chủ chuỗi thiếu branchId -> 400, chi nhánh INACTIVE -> 422, ngày mua tương lai -> 422")
    void createGuards() {
        CurrentUser owner = new CurrentUser(1L, UserRole.SUPER_ADMIN);
        assertThatThrownBy(() -> equipmentService.create(owner, new EquipmentRequest("Máy 1", null, null, null, null, null)))
            .isInstanceOf(InvalidRequestException.class);

        when(branchLookup.isActive(2L)).thenReturn(false);
        assertThatThrownBy(() -> equipmentService.create(owner, new EquipmentRequest("Máy 1", null, null, null, null, 2L)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Chi nhánh không hợp lệ.");

        when(branchLookup.isActive(2L)).thenReturn(true);
        assertThatThrownBy(() -> equipmentService.create(owner,
                new EquipmentRequest("Máy 1", null, null, null, LocalDate.of(2026, 12, 6), 2L)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Ngày mua không được sau hôm nay.");
    }

    @Test
    @DisplayName("EquipmentService.retire: chặn khi còn phiếu mở (422) và ghi AuditLogService khi hợp lệ")
    void retireChecksOpenLogAndAudits() {
        CurrentUser manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);
        Equipment eq = eqEntity(11L, 1L, 2L, EquipmentStatus.GOOD);
        when(equipmentRepo.findLockedById(11L)).thenReturn(Optional.of(eq));
        when(logRepo.findOpenByEquipmentId(11L)).thenReturn(Optional.of(MaintenanceLog.report(11L, 10L, "Hỏng")));

        assertThatThrownBy(() -> equipmentService.retire(manager, 11L))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Thiết bị đang có phiếu bảo trì chưa hoàn tất.");

        when(logRepo.findOpenByEquipmentId(11L)).thenReturn(Optional.empty());
        when(equipmentRepo.saveAndFlush(any(Equipment.class))).thenAnswer(inv -> inv.getArgument(0));
        EquipmentDto retiredDto = new EquipmentDto(11L, 1L, "TB-11", "Máy 11", "Cardio", 2L, "Khu Gym",
            EquipmentStatus.RETIRED, LocalDate.of(2026, 1, 1), null);
        when(query.findEquipmentDto(11L)).thenReturn(Optional.of(retiredDto));

        EquipmentDto res = equipmentService.retire(manager, 11L);
        assertThat(res.status()).isEqualTo(EquipmentStatus.RETIRED);
        verify(auditLogs).record(eq("RETIRE"), eq("equipment"), eq(11L), eq(1L),
            eq(Map.of("status", "GOOD")), eq(Map.of("status", "RETIRED")));
    }

    @Test
    @DisplayName("MaintenanceService.reportBreakdown: gộp vào phiếu SCHEDULED khi máy GOOD (created=false) và ẩn cost cho lễ tân")
    void breakdownMergesScheduledLogAndMasksCostForReceptionist() {
        CurrentUser receptionist = new CurrentUser(20L, UserRole.RECEPTIONIST);
        Equipment eq = eqEntity(15L, 1L, 2L, EquipmentStatus.GOOD);
        MaintenanceLog planned = MaintenanceLog.plan(15L, 10L, "Tra dầu", LocalDate.of(2026, 12, 15));
        ReflectionTestUtils.setField(planned, "id", 40L);

        when(equipmentRepo.findLockedById(15L)).thenReturn(Optional.of(eq));
        when(logRepo.findOpenByEquipmentId(15L)).thenReturn(Optional.of(planned));
        when(query.findReporterName(20L)).thenReturn("Lễ tân An");
        MaintenanceLogDto returnedDto = new MaintenanceLogDto(40L, 15L, "Máy 15", "TB-15", "Khu Gym",
            EquipmentStatus.BROKEN, "Tra dầu\n[Báo hỏng 05/12/2026 – Lễ tân An] Kêu to",
            MaintenanceStatus.SCHEDULED, 10L, "QL", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15),
            null, null, OffsetDateTime.parse("2026-12-01T02:00:00Z"));
        when(query.findMaintenanceLogDto(40L, false)).thenReturn(Optional.of(returnedDto));

        MaintenanceService.BreakdownResult result = maintenanceService.reportBreakdown(
            receptionist, 15L, new BreakdownRequest("Kêu to"));

        assertThat(result.created()).isFalse();
        assertThat(eq.getStatus()).isEqualTo(EquipmentStatus.BROKEN);
        assertThat(planned.getIssue()).contains("[Báo hỏng 05/12/2026 – Lễ tân An] Kêu to");
        assertThat(result.log().cost()).isNull();
    }

    @Test
    @DisplayName("MaintenanceService.complete: kiểm ngày hoàn tất theo ngày VN của created_at (23:30 UTC 02/12 = 03/12 VN)")
    void completeChecksVietnamDateBoundary() {
        CurrentUser manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);
        Equipment eq = eqEntity(15L, 1L, 2L, EquipmentStatus.MAINTENANCE);
        MaintenanceLog log = MaintenanceLog.report(15L, 20L, "Hỏng");
        log.start();
        ReflectionTestUtils.setField(log, "id", 50L);
        ReflectionTestUtils.setField(log, "createdAt", OffsetDateTime.parse("2026-12-02T23:30:00Z"));

        when(query.findEquipmentIdOfLog(50L)).thenReturn(Optional.of(15L));
        when(equipmentRepo.findLockedById(15L)).thenReturn(Optional.of(eq));
        when(logRepo.findById(50L)).thenReturn(Optional.of(log));

        assertThatThrownBy(() -> maintenanceService.complete(manager, 50L,
                new CompleteRequest(LocalDate.of(2026, 12, 2), 0)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Ngày hoàn tất phải từ ngày báo hỏng đến hôm nay.");

        assertThatThrownBy(() -> maintenanceService.plan(manager, 15L,
                new PlanMaintenanceRequest("Tra dầu", LocalDate.of(2026, 12, 4))))
            .isInstanceOf(BusinessRuleException.class);

        when(logRepo.findOpenByEquipmentId(15L)).thenReturn(Optional.of(log));
        assertThatThrownBy(() -> maintenanceService.plan(manager, 15L,
                new PlanMaintenanceRequest("Tra dầu", LocalDate.of(2026, 12, 10))))
            .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("DTO validation & JSON: EquipmentUpdateRequest bỏ qua status/branchId lạ; CompleteRequest chặn cost < 0; BreakdownRequest chặn > 1000 ký tự")
    void dtoValidationAndUnknownProperties() {
        EquipmentUpdateRequest parsed = JsonMapper.builder().build().readValue(
            """
            {"name":"Máy mới","code":"TB-1","status":"GOOD","branchId":2}""",
            EquipmentUpdateRequest.class);
        assertThat(parsed.name()).isEqualTo("Máy mới");
        assertThat(validator.validate(parsed)).isEmpty();

        assertThat(validator.validate(new CompleteRequest(LocalDate.of(2026, 12, 5), -1))).isNotEmpty();
        assertThat(validator.validate(new BreakdownRequest("x".repeat(1001)))).isNotEmpty();
        assertThat(validator.validate(new BreakdownRequest("x".repeat(1000)))).isEmpty();

        JsonMapper mapper = JsonMapper.builder().build();
        CompleteRequest omitted = mapper.readValue("""
            {"completedDate":"2026-12-05","cost":100000}""", CompleteRequest.class);
        assertThat(omitted.isFalseAlarm()).isFalse();

        CompleteRequest explicitFalse = mapper.readValue("""
            {"completedDate":"2026-12-05","cost":0,"falseAlarm":false}""", CompleteRequest.class);
        assertThat(explicitFalse.isFalseAlarm()).isFalse();

        CompleteRequest explicitTrue = mapper.readValue("""
            {"completedDate":"2026-12-05","cost":0,"falseAlarm":true}""", CompleteRequest.class);
        assertThat(explicitTrue.isFalseAlarm()).isTrue();
    }

    @Test
    @DisplayName("MaintenanceService.complete: báo nhầm bắt buộc chi phí 0 (khác 0 → 422), thêm tiền tố Báo nhầm: và đưa thiết bị về GOOD")
    void completeFalseAlarmBusinessRules() {
        CurrentUser manager = new CurrentUser(10L, UserRole.BRANCH_MANAGER);
        Equipment eq = eqEntity(15L, 1L, 2L, EquipmentStatus.BROKEN);
        MaintenanceLog log = MaintenanceLog.report(15L, 20L, "Băng chạy trượt");
        ReflectionTestUtils.setField(log, "id", 51L);
        ReflectionTestUtils.setField(log, "createdAt", OffsetDateTime.parse("2026-12-05T01:00:00Z"));

        when(query.findEquipmentIdOfLog(51L)).thenReturn(Optional.of(15L));
        when(equipmentRepo.findLockedById(15L)).thenReturn(Optional.of(eq));
        when(logRepo.findById(51L)).thenReturn(Optional.of(log));

        // Chi phí > 0 khi falseAlarm = true -> 422
        assertThatThrownBy(() -> maintenanceService.complete(manager, 51L,
                new CompleteRequest(LocalDate.of(2026, 12, 5), 50_000, true)))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessage("Phiếu báo nhầm phải có chi phí bằng 0.");
        assertThat(log.getStatus()).isEqualTo(MaintenanceStatus.REPORTED);
        assertThat(log.getIssue()).isEqualTo("Băng chạy trượt");
        assertThat(eq.getStatus()).isEqualTo(EquipmentStatus.BROKEN);

        // Bỏ trống cost khi falseAlarm = true -> chuẩn hóa về 0, thêm tiền tố, thiết bị GOOD
        MaintenanceLogDto expectedDto = new MaintenanceLogDto(51L, 15L, "Máy 15", "TB-15", "Khu Gym",
            EquipmentStatus.GOOD, "Báo nhầm: Băng chạy trượt", MaintenanceStatus.DONE, 20L, "LT",
            LocalDate.of(2026, 12, 5), null, LocalDate.of(2026, 12, 5), 0,
            OffsetDateTime.parse("2026-12-05T01:00:00Z"));
        when(query.findMaintenanceLogDto(51L, true)).thenReturn(Optional.of(expectedDto));

        MaintenanceLogDto result = maintenanceService.complete(manager, 51L,
            new CompleteRequest(LocalDate.of(2026, 12, 5), null, true));

        assertThat(log.getStatus()).isEqualTo(MaintenanceStatus.DONE);
        assertThat(log.getCost()).isZero();
        assertThat(log.getIssue()).isEqualTo("Báo nhầm: Băng chạy trượt");
        assertThat(eq.getStatus()).isEqualTo(EquipmentStatus.GOOD);
        assertThat(result.issue()).isEqualTo("Báo nhầm: Băng chạy trượt");
        assertThat(result.cost()).isZero();
    }
}
