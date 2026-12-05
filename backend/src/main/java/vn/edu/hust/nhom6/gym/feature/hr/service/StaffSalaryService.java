package vn.edu.hust.nhom6.gym.feature.hr.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ForbiddenException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffListDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffSalaryDto;
import vn.edu.hust.nhom6.gym.feature.hr.dto.StaffSalaryRequest;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository;
import vn.edu.hust.nhom6.gym.feature.hr.repository.HrStaffRepository.StaffRow;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Nghiệp vụ xem danh sách nhân viên và cập nhật lương/hoa hồng (F13).
 */
@Service
public class StaffSalaryService {

    private static final Collator VI_COLLATOR = Collator.getInstance(Locale.forLanguageTag("vi-VN"));
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final HrStaffRepository hrStaffRepository;
    private final HrScope hrScope;
    private final StaffService staffService;
    private final AuditLogService auditLogService;
    private final VnTime vnTime;

    public StaffSalaryService(
            HrStaffRepository hrStaffRepository,
            HrScope hrScope,
            StaffService staffService,
            AuditLogService auditLogService,
            VnTime vnTime) {
        this.hrStaffRepository = hrStaffRepository;
        this.hrScope = hrScope;
        this.staffService = staffService;
        this.auditLogService = auditLogService;
        this.vnTime = vnTime;
    }

    /**
     * Lấy danh sách nhân viên đang hoạt động của chi nhánh kèm quyền sửa lương.
     */
    @Transactional(readOnly = true)
    public StaffListDto list(CurrentUser user, Long requestedBranchId) {
        BranchOptionRow branch = hrScope.resolveBranch(user, requestedBranchId);
        List<StaffRow> rows = hrStaffRepository.listActiveByBranch(branch.id());

        Comparator<StaffRow> comparator = Comparator
                .<StaffRow>comparingInt(r -> roleOrder(r.role()))
                .thenComparing(StaffRow::fullName, VI_COLLATOR);

        List<StaffSalaryDto> items = rows.stream()
                .filter(r -> r.role() != UserRole.SUPER_ADMIN)
                .sorted(comparator)
                .map(r -> toDto(r, canEdit(user, r)))
                .toList();

        return new StaffListDto(hrScope.toDto(branch), items);
    }

    /**
     * Cập nhật lương cơ bản và tỷ lệ hoa hồng của nhân viên.
     */
    @Transactional
    public StaffSalaryDto update(CurrentUser user, Long staffId, StaffSalaryRequest request) {
        StaffRow target = hrStaffRepository.lockById(staffId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân viên."));

        if (!user.isOwner()) {
            if (user.role() != UserRole.BRANCH_MANAGER) {
                throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này.");
            }
            Long managerBranchId = staffService.requireBranchId(user.userId());
            hrScope.requireSameBranch(managerBranchId, target.branchId());
            if (Objects.equals(target.userId(), user.userId())
                    || target.role() == UserRole.BRANCH_MANAGER
                    || target.role() == UserRole.SUPER_ADMIN) {
                throw new ForbiddenException("Bạn không có quyền thực hiện thao tác này.");
            }
        }

        if (!target.isActive()) {
            throw new BusinessRuleException("Nhân viên đã ngừng làm việc.");
        }

        BigDecimal newRate;
        if (target.role() != UserRole.TRAINER) {
            if (request.commissionPercent() != null) {
                throw new BusinessRuleException("Chỉ huấn luyện viên có tỷ lệ hoa hồng.");
            }
            newRate = null;
        } else {
            newRate = request.commissionPercent() == null
                    ? null
                    : normalizeDecimal(request.commissionPercent().divide(HUNDRED, 4, RoundingMode.HALF_UP));
        }

        BigDecimal oldRate = normalizeDecimal(target.commissionRate());
        Map<String, Object> oldValues = new LinkedHashMap<>();
        Map<String, Object> newValues = new LinkedHashMap<>();

        if (target.baseSalary() != request.baseSalary()) {
            oldValues.put("baseSalary", target.baseSalary());
            newValues.put("baseSalary", request.baseSalary());
        }
        if (!decimalEquals(oldRate, newRate)) {
            oldValues.put("commissionRate", oldRate);
            newValues.put("commissionRate", newRate);
        }

        if (!newValues.isEmpty()) {
            hrStaffRepository.updateSalary(target.id(), request.baseSalary(), newRate, vnTime.now());
            auditLogService.record(
                    AuditLogService.UPDATE, "staff", target.id(), target.branchId(), oldValues, newValues);
        }

        StaffRow updated = new StaffRow(
                target.id(),
                target.userId(),
                target.branchId(),
                target.staffCode(),
                target.fullName(),
                target.phone(),
                target.role(),
                request.baseSalary(),
                newRate,
                target.status());
        return toDto(updated, canEdit(user, updated));
    }

    private StaffSalaryDto toDto(StaffRow row, boolean canEditSalary) {
        BigDecimal commissionPercent = null;
        if (row.role() == UserRole.TRAINER && row.commissionRate() != null) {
            commissionPercent = normalizeDecimal(row.commissionRate().multiply(HUNDRED));
        }
        return new StaffSalaryDto(
                row.id(),
                row.staffCode(),
                row.fullName(),
                row.role(),
                row.phone(),
                row.baseSalary(),
                commissionPercent,
                canEditSalary);
    }

    private boolean canEdit(CurrentUser user, StaffRow row) {
        if (user.isOwner()) {
            return true;
        }
        return user.role() == UserRole.BRANCH_MANAGER
                && !Objects.equals(row.userId(), user.userId())
                && row.role() != UserRole.BRANCH_MANAGER;
    }

    private int roleOrder(UserRole role) {
        return switch (role) {
            case BRANCH_MANAGER -> 0;
            case RECEPTIONIST -> 1;
            case TRAINER -> 2;
            default -> 3;
        };
    }

    private BigDecimal normalizeDecimal(BigDecimal value) {
        if (value == null) {
            return null;
        }
        return value.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : value.stripTrailingZeros();
    }

    private boolean decimalEquals(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.compareTo(b) == 0;
    }
}
