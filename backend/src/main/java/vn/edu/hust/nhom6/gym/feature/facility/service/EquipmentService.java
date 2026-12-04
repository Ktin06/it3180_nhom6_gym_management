package vn.edu.hust.nhom6.gym.feature.facility.service;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentRequest;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentUpdateRequest;
import vn.edu.hust.nhom6.gym.feature.facility.entity.Equipment;
import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;
import vn.edu.hust.nhom6.gym.feature.facility.repository.EquipmentQueryRepository;
import vn.edu.hust.nhom6.gym.feature.facility.repository.EquipmentRepository;
import vn.edu.hust.nhom6.gym.feature.facility.repository.MaintenanceLogRepository;

/**
 * Nghiệp vụ danh sách, thêm, sửa và thanh lý thiết bị (F11 T019, T022, T023, UC-F11.1, UC-F11.2, BR-F11-01 đến -06,
 * BR-F11-12).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentService {
    public static final String EQUIPMENT_NOT_FOUND = "Thiết bị không tồn tại trên hệ thống.";
    static final String DUPLICATE_CODE = "Mã tài sản đã được dùng cho thiết bị khác.";
    static final String INVALID_ROOM = "Phòng không hợp lệ.";
    static final String INVALID_BRANCH = "Chi nhánh không hợp lệ.";
    static final String MISSING_BRANCH = "Chủ chuỗi phải chọn chi nhánh khi thêm thiết bị.";
    static final String FUTURE_PURCHASE_DATE = "Ngày mua không được sau hôm nay.";
    static final String ALREADY_RETIRED = "Thiết bị đã thanh lý.";
    static final String HAS_OPEN_LOG = "Thiết bị đang có phiếu bảo trì chưa hoàn tất.";

    private final EquipmentRepository equipmentRepo;
    private final MaintenanceLogRepository logRepo;
    private final EquipmentQueryRepository query;
    private final FacilityScope scope;
    private final BranchLookupService branchLookup;
    private final AuditLogService auditLogs;
    private final VnTime vnTime;

    /** Danh sách thiết bị phân trang (UC-F11.1): mặc định ẩn {@code RETIRED} khi không lọc {@code status}. */
    public PageResponse<EquipmentDto> list(CurrentUser me, Long branchId, Long roomId, EquipmentStatus status,
            String keyword, int page, int size) {
        Long effectiveBranchId = scope.resolveBranch(me, branchId);
        return query.search(effectiveBranchId, roomId, status, keyword, page, size);
    }

    /** Thêm thiết bị mới ở trạng thái {@code GOOD} (UC-F11.2, BR-F11-01 đến -04). */
    @Transactional
    public EquipmentDto create(CurrentUser me, EquipmentRequest request) {
        Long targetBranchId = resolveTargetBranchForCreate(me, request.branchId());
        validatePurchasedAt(request.purchasedAt());
        if (request.roomId() != null && !query.isActiveRoomInBranch(request.roomId(), targetBranchId)) {
            throw new BusinessRuleException(INVALID_ROOM);
        }
        String code = normalizeOptional(request.code());
        if (code != null && equipmentRepo.existsByCode(code)) {
            throw new ConflictException(DUPLICATE_CODE);
        }
        Equipment created = Equipment.create(
            targetBranchId,
            request.roomId(),
            code,
            request.name().trim(),
            normalizeOptional(request.type()),
            request.purchasedAt());
        Equipment saved = saveCheckingUniqueCode(created);
        return query.findEquipmentDto(saved.getId()).orElseThrow();
    }

    /**
     * Sửa thông tin thiết bị (UC-F11.2): khóa dòng thiết bị, không đổi {@code status}/{@code branchId}; chỉ kiểm phòng
     * {@code ACTIVE} khi đổi sang phòng khác (BR-F11-04, AC-F11.2.1-11).
     */
    @Transactional
    public EquipmentDto update(CurrentUser me, Long id, EquipmentUpdateRequest request) {
        Equipment eq = loadLockedInScope(me, id);
        if (eq.isRetired()) {
            throw new BusinessRuleException(ALREADY_RETIRED);
        }
        validatePurchasedAt(request.purchasedAt());
        if (!Objects.equals(eq.getRoomId(), request.roomId())
                && request.roomId() != null
                && !query.isActiveRoomInBranch(request.roomId(), eq.getBranchId())) {
            throw new BusinessRuleException(INVALID_ROOM);
        }
        String code = normalizeOptional(request.code());
        if (code != null && equipmentRepo.existsByCodeAndIdNot(code, eq.getId())) {
            throw new ConflictException(DUPLICATE_CODE);
        }
        eq.updateInfo(
            request.name().trim(),
            code,
            normalizeOptional(request.type()),
            request.roomId(),
            request.purchasedAt());
        Equipment saved = saveCheckingUniqueCode(eq);
        return query.findEquipmentDto(saved.getId()).orElseThrow();
    }

    /**
     * Thanh lý thiết bị (UC-F11.2 A1, BR-F11-06, BR-F11-12): khóa dòng thiết bị, chặn khi đã thanh lý hoặc còn phiếu
     * mở, đổi {@code RETIRED} và ghi nhật ký {@code audit_logs} qua {@link AuditLogService}.
     */
    @Transactional
    public EquipmentDto retire(CurrentUser me, Long id) {
        Equipment eq = loadLockedInScope(me, id);
        if (eq.isRetired()) {
            throw new BusinessRuleException(ALREADY_RETIRED);
        }
        if (logRepo.findOpenByEquipmentId(eq.getId()).isPresent()) {
            throw new BusinessRuleException(HAS_OPEN_LOG);
        }
        String oldStatus = eq.getStatus().name();
        eq.retire();
        equipmentRepo.saveAndFlush(eq);
        auditLogs.record(
            "RETIRE",
            "equipment",
            eq.getId(),
            eq.getBranchId(),
            Map.of("status", oldStatus),
            Map.of("status", EquipmentStatus.RETIRED.name()));
        return query.findEquipmentDto(eq.getId()).orElseThrow();
    }

    private Equipment loadLockedInScope(CurrentUser me, Long id) {
        Equipment eq = equipmentRepo.findLockedById(id)
            .orElseThrow(() -> new NotFoundException(EQUIPMENT_NOT_FOUND));
        try {
            scope.requireInScope(me, eq.getBranchId());
        } catch (NotFoundException ex) {
            throw new NotFoundException(EQUIPMENT_NOT_FOUND);
        }
        return eq;
    }

    private Long resolveTargetBranchForCreate(CurrentUser me, Long requestedBranchId) {
        if (me.isOwner()) {
            if (requestedBranchId == null) {
                throw new InvalidRequestException(MISSING_BRANCH);
            }
            if (!branchLookup.isActive(requestedBranchId)) {
                throw new BusinessRuleException(INVALID_BRANCH);
            }
            return requestedBranchId;
        }
        return scope.resolveBranch(me, null);
    }

    private void validatePurchasedAt(LocalDate purchasedAt) {
        if (purchasedAt != null && purchasedAt.isAfter(vnTime.today())) {
            throw new BusinessRuleException(FUTURE_PURCHASE_DATE);
        }
    }

    private Equipment saveCheckingUniqueCode(Equipment equipment) {
        try {
            return equipmentRepo.saveAndFlush(equipment);
        } catch (DataIntegrityViolationException ex) {
            String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
            if (cause.contains("uq_equipment_code")) {
                throw new ConflictException(DUPLICATE_CODE);
            }
            throw ex;
        }
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
