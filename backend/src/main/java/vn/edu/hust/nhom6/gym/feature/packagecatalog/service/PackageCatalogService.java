package vn.edu.hust.nhom6.gym.feature.packagecatalog.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.annotation.Validated;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.branch.entity.BranchStatus;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchRepository;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.dto.PackageDeactivationDto;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.dto.UpdatePackageRequest;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.dto.CreatePackageRequest;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.dto.PackageDetailDto;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.GymPackage;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.dto.PackageSummaryDto;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.dto.SellablePackage;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageStatus;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.mapper.PackageMapper;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.repository.PackageRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Danh mục gói tập (F3). Vai trò đã được controller kiểm tra bằng {@code @PreAuthorize}; service chỉ kiểm tra
 * chi nhánh (gói phải thuộc chi nhánh của quản lý) và quy tắc nghiệp vụ, không lặp lại kiểm tra vai trò.
 */
@Service
@RequiredArgsConstructor
@Validated
@Transactional(readOnly = true)
public class PackageCatalogService {
    private final PackageRepository packages;
    private final StaffService staff;
    private final BranchLookupService branches;
    private final BranchRepository branchRepository;
    private final Validator validator;
    private final AuditLogService auditLogService;

    @Transactional
    public PackageDeactivationDto deactivate(CurrentUser me, @NotNull @Positive Long id) {
        var item = findOwnedPackageForUpdate(id, me);
        if (item.getStatus() == PackageStatus.INACTIVE) {
            throw new BusinessRuleException("Gói tập này đã ở trạng thái ngừng bán.");
        }
        item.deactivate();
        packages.flush();
        auditLogService.record(AuditLogService.DEACTIVATE, "packages", item.getId(), item.getBranchId(),
            Map.of("status", "ACTIVE"), Map.of("status", "INACTIVE"));
        return PackageMapper.deactivation(item);
    }

    @Transactional
    public PackageDetailDto update(CurrentUser me, @Positive Long id, @NotNull @Valid UpdatePackageRequest request) {
        var item = findOwnedPackageForUpdate(id, me);
        var merged = new CreatePackageRequest(item.getCode(),
            request.has("name") ? request.getName() : item.getName(), item.getType(),
            request.has("durationDays") ? request.getDurationDays() : item.getDurationDays(),
            request.has("sessionCount") ? request.getSessionCount() : item.getSessionCount(),
            request.has("price") ? request.getPrice() : item.getPrice(),
            request.has("description") ? request.getDescription() : item.getDescription());
        var errors = validator.validate(merged);
        if (!errors.isEmpty()) { throw new ConstraintViolationException(errors); }

        Map<String, Object> oldMap = new LinkedHashMap<>();
        Map<String, Object> newMap = new LinkedHashMap<>();
        recordDiff(oldMap, newMap, "name", item.getName(), merged.name());
        recordDiff(oldMap, newMap, "durationDays", item.getDurationDays(), merged.durationDays());
        recordDiff(oldMap, newMap, "sessionCount", item.getSessionCount(), merged.sessionCount());
        recordDiff(oldMap, newMap, "price", item.getPrice(), merged.price());
        recordDiff(oldMap, newMap, "description", item.getDescription(), merged.description());

        item.updateDetails(merged.name(), merged.durationDays(), merged.sessionCount(), merged.price(), merged.description());
        // Hibernate dirty checking: body rỗng/giá trị như cũ không phát UPDATE hoặc đổi audit.
        packages.flush();
        if (!oldMap.isEmpty()) {
            auditLogService.record(AuditLogService.UPDATE, "packages", item.getId(), item.getBranchId(), oldMap, newMap);
        }
        return PackageMapper.detail(item);
    }

    private static void recordDiff(Map<String, Object> oldMap, Map<String, Object> newMap,
            String field, Object oldVal, Object newVal) {
        if (!Objects.equals(oldVal, newVal)) {
            oldMap.put(field, oldVal);
            newMap.put(field, newVal);
        }
    }

    public PageResponse<PackageSummaryDto> list(CurrentUser me, PackageType type,
            PackageStatus status, int page, int size) {
        return list(me, type, status, null, page, size);
    }

    public PageResponse<PackageSummaryDto> list(CurrentUser me, PackageType type,
            PackageStatus status, Long requestedBranchId, int page, int size) {
        boolean allBranches = me.isOwner() && requestedBranchId == null;
        Long branchId;
        if (me.isOwner()) {
            if (requestedBranchId != null && !branches.exists(requestedBranchId)) {
                throw new NotFoundException("Không tìm thấy chi nhánh.");
            }
            branchId = requestedBranchId;
        } else {
            branchId = staff.requireBranchId(me.userId());
        }
        return PageResponse.of(packages.search(allBranches, branchId, type, status,
            PageRequest.of(page, size, Sort.by("type", "name", "id"))), PackageMapper::summary);
    }

    @Transactional
    public PackageDetailDto create(CurrentUser me, @NotNull @Valid CreatePackageRequest request) {
        Long branchId;
        if (me.isOwner()) {
            branchId = request.branchId();
            if (branchId != null) {
                var branch = branchRepository.findForShare(branchId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy chi nhánh."));
                if (branch.getStatus() != BranchStatus.ACTIVE) {
                    throw new BusinessRuleException("Chi nhánh đã ngừng hoạt động.");
                }
            }
        } else {
            branchId = staff.requireBranchId(me.userId());
        }
        if (packages.existsByCode(request.code())) { throw duplicateCode(request.code()); }
        var item = GymPackage.create(branchId, request.code(), request.name(), request.type(),
            request.durationDays(), request.sessionCount(), request.price(), request.description());
        try {
            var saved = packages.saveAndFlush(item);
            if (saved.getBranchId() == null) {
                Map<String, Object> newMap = new LinkedHashMap<>();
                newMap.put("code", saved.getCode());
                newMap.put("name", saved.getName());
                newMap.put("type", saved.getType().name());
                newMap.put("durationDays", saved.getDurationDays());
                if (saved.getSessionCount() != null) {
                    newMap.put("sessionCount", saved.getSessionCount());
                }
                newMap.put("price", saved.getPrice());
                if (saved.getDescription() != null) {
                    newMap.put("description", saved.getDescription());
                }
                newMap.put("status", saved.getStatus().name());
                auditLogService.record(AuditLogService.CREATE, "packages", saved.getId(), null, null, newMap);
            }
            return PackageMapper.detail(saved);
        } catch (DataIntegrityViolationException ex) {
            // Flush để bắt UNIQUE ngay trong service; không truy vấn/thử lại trong transaction đã lỗi.
            for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
                if (cause instanceof org.hibernate.exception.ConstraintViolationException violation
                        && "uq_packages_code".equals(violation.getConstraintName())) {
                    throw duplicateCode(request.code());
                }
            }
            throw ex;
        }
    }

    /** Chụp thông số bán dưới khóa đọc, dùng trong giao dịch tạo hóa đơn. */
    @Transactional
    public SellablePackage requireSellable(Long packageId, Long branchId) {
        var item = packages.findForShare(packageId)
            .orElseThrow(() -> new NotFoundException("Gói tập không tồn tại trên hệ thống."));
        if (item.getStatus() != PackageStatus.ACTIVE) {
            throw new BusinessRuleException("Gói tập này đã ngừng bán.");
        }
        if (item.getBranchId() != null && !item.getBranchId().equals(branchId)) {
            throw new BusinessRuleException("Gói tập này không áp dụng tại chi nhánh của bạn.");
        }
        return new SellablePackage(item.getId(), item.getName(), item.getType(), item.getBranchId(),
            item.getDurationDays(), item.getSessionCount(), item.getPrice());
    }

    private GymPackage findOwnedPackageForUpdate(Long id, CurrentUser me) {
        var item = packages.findForUpdate(id)
            .orElseThrow(() -> new NotFoundException("Gói tập không tồn tại trên hệ thống."));
        if (!me.isOwner()) {
            Long branchId = staff.requireBranchId(me.userId());
            if (!branchId.equals(item.getBranchId())) {
                throw new AccessDeniedException("Bạn không có quyền thực hiện thao tác này.");
            }
        }
        return item;
    }

    private ConflictException duplicateCode(String code) {
        return new ConflictException("Mã gói '" + code + "' đã tồn tại trên hệ thống.");
    }
}
