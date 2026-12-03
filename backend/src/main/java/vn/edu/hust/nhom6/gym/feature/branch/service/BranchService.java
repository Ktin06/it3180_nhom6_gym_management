package vn.edu.hust.nhom6.gym.feature.branch.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.common.util.PhoneUtils;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchDto;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchOpenItemsDto;
import vn.edu.hust.nhom6.gym.feature.branch.dto.BranchRequest;
import vn.edu.hust.nhom6.gym.feature.branch.entity.Branch;
import vn.edu.hust.nhom6.gym.feature.branch.entity.BranchStatus;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchOpenItemsRepository;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Nghiệp vụ quản lý chi nhánh (F18, UC-F18.1 đến UC-F18.3, BR-F18-01 đến BR-F18-05, BR-F18-13).
 *
 * <p>Giữ nguyên {@link BranchLookupService} và {@code BranchLookupRepository} cho các chức năng khác (research R2).
 * Mọi thao tác ghi khóa dòng {@code branches} ({@code PESSIMISTIC_WRITE}, research R3) và ghi nhật ký qua
 * {@link AuditLogService} trong cùng giao dịch (research R12).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchService {
    static final String BRANCH_NOT_FOUND = "Không tìm thấy chi nhánh.";
    static final String DEFAULT_BRANCH_PROTECTED =
        "Không thể ngừng chi nhánh mặc định, vì hội viên tự đăng ký được gắn vào chi nhánh này.";
    static final String ALREADY_INACTIVE = "Chi nhánh đã ngừng hoạt động.";
    static final String ALREADY_ACTIVE = "Chi nhánh đang hoạt động.";

    private final BranchRepository branches;
    private final BranchOpenItemsRepository openItems;
    private final StaffService staffService;
    private final AuditLogService auditLogs;
    private final VnTime vnTime;

    /**
     * Danh sách chi nhánh (UC-F18.1): chủ chuỗi xem mọi chi nhánh (lọc tùy chọn theo {@code status}), sắp theo mã;
     * nhân viên chi nhánh nhận mảng đúng một phần tử là chi nhánh mình (bỏ qua {@code status}, research R11).
     */
    public List<BranchDto> list(CurrentUser me, BranchStatus status) {
        if (me.isOwner()) {
            List<Branch> rows = status == null
                ? branches.findAllByOrderByCodeAsc()
                : branches.findByStatusOrderByCodeAsc(status);
            return rows.stream().map(BranchDto::of).toList();
        }
        Long staffBranchId = staffService.requireBranchId(me.userId());
        Branch own = branches.findById(staffBranchId)
            .orElseThrow(() -> new NotFoundException(BRANCH_NOT_FOUND));
        return List.of(BranchDto.of(own));
    }

    /** Chi tiết một chi nhánh (UC-F18.1): nhân viên xem chi nhánh khác trả {@code 404}. */
    public BranchDto detail(CurrentUser me, Long id) {
        if (!me.isOwner()) {
            Long staffBranchId = staffService.requireBranchId(me.userId());
            if (!staffBranchId.equals(id)) {
                throw new NotFoundException(BRANCH_NOT_FOUND);
            }
        }
        Branch branch = branches.findById(id)
            .orElseThrow(() -> new NotFoundException(BRANCH_NOT_FOUND));
        return BranchDto.of(branch);
    }

    /** Chủ chuỗi thêm chi nhánh mới ở trạng thái {@code ACTIVE} và ghi nhật ký {@code CREATE} (UC-F18.2). */
    @Transactional
    public BranchDto create(BranchRequest request) {
        String code = request.code().trim();
        if (branches.existsByCode(code)) {
            throw duplicateCode(code);
        }
        Branch created = Branch.create(
            code,
            request.name().trim(),
            normalizeOptionalText(request.address()),
            normalizeOptionalPhone(request.phone()),
            request.openTime(),
            request.closeTime(),
            request.capacity());
        Branch saved = saveCheckingDuplicateCode(created, code);
        auditLogs.record(AuditLogService.CREATE, "branches", saved.getId(), saved.getId(), null, snapshot(saved));
        return BranchDto.of(saved);
    }

    /**
     * Chủ chuỗi sửa chi nhánh (UC-F18.2): bỏ qua {@code code}; khóa dòng trước khi sửa; chỉ ghi nhật ký {@code UPDATE}
     * các trường thực sự thay đổi (không đổi gì thì không ghi).
     */
    @Transactional
    public BranchDto update(Long id, BranchRequest request) {
        Branch branch = branches.findForUpdate(id)
            .orElseThrow(() -> new NotFoundException(BRANCH_NOT_FOUND));
        String newName = request.name().trim();
        String newAddress = normalizeOptionalText(request.address());
        String newPhone = normalizeOptionalPhone(request.phone());

        Map<String, Object> oldChanged = new LinkedHashMap<>();
        Map<String, Object> newChanged = new LinkedHashMap<>();
        recordDiff(oldChanged, newChanged, "name", branch.getName(), newName);
        recordDiff(oldChanged, newChanged, "address", branch.getAddress(), newAddress);
        recordDiff(oldChanged, newChanged, "phone", branch.getPhone(), newPhone);
        recordDiff(oldChanged, newChanged, "openTime",
            branch.getOpenTime().format(BranchDto.HOUR_MINUTE), request.openTime().format(BranchDto.HOUR_MINUTE));
        recordDiff(oldChanged, newChanged, "closeTime",
            branch.getCloseTime().format(BranchDto.HOUR_MINUTE), request.closeTime().format(BranchDto.HOUR_MINUTE));
        recordDiff(oldChanged, newChanged, "capacity", branch.getCapacity(), request.capacity());

        branch.update(newName, newAddress, newPhone, request.openTime(), request.closeTime(), request.capacity());
        Branch saved = branches.saveAndFlush(branch);
        if (!oldChanged.isEmpty()) {
            auditLogs.record(AuditLogService.UPDATE, "branches", saved.getId(), saved.getId(), oldChanged, newChanged);
        }
        return BranchDto.of(saved);
    }

    /** Đếm 5 nhóm việc còn dở của chi nhánh trước khi ngừng hoạt động (UC-F18.3, BR-F18-02). */
    public BranchOpenItemsDto openItems(Long id) {
        if (!branches.existsById(id)) {
            throw new NotFoundException(BRANCH_NOT_FOUND);
        }
        return openItems.count(id, vnTime.now());
    }

    /**
     * Chủ chuỗi ngừng hoạt động chi nhánh (UC-F18.3, BR-F18-02, BR-F18-03): khóa dòng trước khi kiểm trạng thái; chặn
     * ngừng {@code CN01} và chi nhánh đã {@code INACTIVE}; không tự đổi dữ liệu các bảng khác.
     */
    @Transactional
    public BranchDto deactivate(Long id) {
        Branch branch = branches.findForUpdate(id)
            .orElseThrow(() -> new NotFoundException(BRANCH_NOT_FOUND));
        if (branch.isDefaultBranch()) {
            throw new BusinessRuleException(DEFAULT_BRANCH_PROTECTED);
        }
        if (branch.getStatus() == BranchStatus.INACTIVE) {
            throw new BusinessRuleException(ALREADY_INACTIVE);
        }
        branch.deactivate();
        Branch saved = branches.saveAndFlush(branch);
        auditLogs.record(AuditLogService.UPDATE, "branches", saved.getId(), saved.getId(),
            Map.of("status", BranchStatus.ACTIVE.name()), Map.of("status", BranchStatus.INACTIVE.name()));
        return BranchDto.of(saved);
    }

    /** Chủ chuỗi mở lại chi nhánh đang {@code INACTIVE} (UC-F18.3 A1). */
    @Transactional
    public BranchDto activate(Long id) {
        Branch branch = branches.findForUpdate(id)
            .orElseThrow(() -> new NotFoundException(BRANCH_NOT_FOUND));
        if (branch.getStatus() == BranchStatus.ACTIVE) {
            throw new BusinessRuleException(ALREADY_ACTIVE);
        }
        branch.activate();
        Branch saved = branches.saveAndFlush(branch);
        auditLogs.record(AuditLogService.UPDATE, "branches", saved.getId(), saved.getId(),
            Map.of("status", BranchStatus.INACTIVE.name()), Map.of("status", BranchStatus.ACTIVE.name()));
        return BranchDto.of(saved);
    }

    private Branch saveCheckingDuplicateCode(Branch branch, String code) {
        try {
            return branches.saveAndFlush(branch);
        } catch (DataIntegrityViolationException ex) {
            String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
            if (cause.contains("uq_branches_code")) {
                throw duplicateCode(code);
            }
            throw ex;
        }
    }

    private static ConflictException duplicateCode(String code) {
        return new ConflictException("Mã chi nhánh '" + code + "' đã tồn tại.");
    }

    private static String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String normalizeOptionalPhone(String rawPhone) {
        if (rawPhone == null || rawPhone.isBlank()) {
            return null;
        }
        return PhoneUtils.normalizePhone(rawPhone);
    }

    private static Map<String, Object> snapshot(Branch branch) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", branch.getCode());
        map.put("name", branch.getName());
        map.put("address", branch.getAddress());
        map.put("phone", branch.getPhone());
        map.put("openTime", branch.getOpenTime().format(BranchDto.HOUR_MINUTE));
        map.put("closeTime", branch.getCloseTime().format(BranchDto.HOUR_MINUTE));
        map.put("capacity", branch.getCapacity());
        map.put("status", branch.getStatus().name());
        return map;
    }

    private static void recordDiff(Map<String, Object> oldChanged, Map<String, Object> newChanged,
            String field, Object oldValue, Object newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            oldChanged.put(field, oldValue);
            newChanged.put(field, newValue);
        }
    }
}
