package vn.edu.hust.nhom6.gym.feature.promotion.service;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.branch.repository.BranchLookupRepository.BranchOptionRow;
import vn.edu.hust.nhom6.gym.feature.branch.service.BranchLookupService;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.CreatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.PromotionDto;
import vn.edu.hust.nhom6.gym.feature.promotion.dto.UpdatePromotionRequest;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionDisplayStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionStatus;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionType;
import vn.edu.hust.nhom6.gym.feature.promotion.repository.PromotionRepository;

/**
 * Nghiệp vụ quản lý mã giảm giá: tạo, sửa, ngừng, mở lại, xem danh sách và chi tiết (F14 T012, T017, T018, T022;
 * UC-F14.1 đến UC-F14.3, BR-F14-01, BR-F14-02, BR-F14-09 đến BR-F14-13).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromotionService {
    static final String DUPLICATE_CODE = "Mã khuyến mãi đã tồn tại.";
    static final String VERSION_CONFLICT = "Mã khuyến mãi vừa được cập nhật bởi thao tác khác. Vui lòng tải lại.";
    static final String INVALID_PERCENT_VALUE = "Mức giảm theo phần trăm phải từ 1 đến 100.";
    static final String INVALID_FIXED_VALUE = "Số tiền giảm phải từ 1.000 đ.";
    static final String MAX_DISCOUNT_ONLY_FOR_PERCENT = "Chỉ mã giảm theo phần trăm mới có mức giảm tối đa.";
    static final String INVALID_MAX_DISCOUNT = "Mức giảm tối đa phải từ 1.000 đ.";
    static final String END_BEFORE_START = "Thời điểm kết thúc phải sau thời điểm bắt đầu.";
    static final String END_NOT_IN_FUTURE = "Thời điểm kết thúc phải sau thời điểm hiện tại.";
    static final String INVALID_USAGE_LIMIT = "Số lượt tối đa phải từ 1 trở lên.";
    static final String DISCOUNT_LOCKED_AFTER_USE =
        "Mã khuyến mãi đã được dùng, không đổi được mức giảm. Hãy tạo mã mới.";
    static final String ALREADY_IN_STATUS = "Mã khuyến mãi đã ở trạng thái này.";

    private final PromotionRepository promotions;
    private final PromotionScope scope;
    private final BranchLookupService branchLookup;
    private final AuditLogService auditLogs;
    private final VnTime vnTime;

    /** Tạo mã khuyến mãi mới ở trạng thái {@code ACTIVE} và ghi nhật ký {@code CREATE} (UC-F14.1). */
    @Transactional
    public PromotionDto create(CurrentUser me, CreatePromotionRequest request) {
        String code = PromotionCodes.normalizeAndValidate(request.code());
        Long branchId = scope.branchForCreate(me, request.branchId());
        OffsetDateTime now = vnTime.now();

        validateBusinessRules(request.type(), request.value(), request.maxDiscount(),
            request.startAt(), request.endAt(), request.usageLimit(), true, now);

        if (promotions.existsByCode(code)) {
            throw new ConflictException(DUPLICATE_CODE);
        }

        Promotion created = Promotion.create(
            branchId,
            code,
            request.type(),
            request.value(),
            request.maxDiscount(),
            request.minAmount(),
            request.startAt(),
            request.endAt(),
            request.usageLimit());
        Promotion saved = saveCheckingDuplicateCode(created);

        auditLogs.record(AuditLogService.CREATE, "promotions", saved.getId(), saved.getBranchId(), null,
            createAuditSnapshot(saved));
        return PromotionDto.of(saved, branchName(saved.getBranchId()), now);
    }

    /**
     * Sửa mã khuyến mãi (UC-F14.2, BR-F14-10, BR-F14-12):
     * kiểm khóa lạc quan {@code version}; khóa mức giảm khi {@code usedCount > 0};
     * chỉ kiểm {@code endAt > now} khi {@code endAt} thay đổi; ghi nhật ký {@code UPDATE} các trường đổi.
     */
    @Transactional
    public PromotionDto update(CurrentUser me, Long id, UpdatePromotionRequest request) {
        Promotion promo = loadOrNotFound(id);
        scope.requireEditable(me, promo);
        if (!Objects.equals(promo.getVersion(), request.version())) {
            throw new ConflictException(VERSION_CONFLICT);
        }

        OffsetDateTime now = vnTime.now();
        boolean endChanged = !sameInstant(promo.getEndAt(), request.endAt());
        validateBusinessRules(request.type(), request.value(), request.maxDiscount(),
            request.startAt(), request.endAt(), request.usageLimit(), endChanged, now);

        if (request.usageLimit() != null && request.usageLimit() < promo.getUsedCount()) {
            throw new BusinessRuleException(
                "Số lượt tối đa không được nhỏ hơn số lượt đã dùng (" + promo.getUsedCount() + ").");
        }

        if (promo.getUsedCount() > 0 && isDiscountConfigChanged(promo, request)) {
            throw new BusinessRuleException(DISCOUNT_LOCKED_AFTER_USE);
        }

        Map<String, Object> oldChanged = new LinkedHashMap<>();
        Map<String, Object> newChanged = new LinkedHashMap<>();
        diff(oldChanged, newChanged, "type", promo.getType().name(), request.type().name());
        diff(oldChanged, newChanged, "value", promo.getValue(), request.value());
        diff(oldChanged, newChanged, "maxDiscount", promo.getMaxDiscount(), request.maxDiscount());
        diff(oldChanged, newChanged, "minAmount", promo.getMinAmount(), request.minAmount());
        if (!sameInstant(promo.getStartAt(), request.startAt())) {
            oldChanged.put("startAt", promo.getStartAt().toInstant().toString());
            newChanged.put("startAt", request.startAt().toInstant().toString());
        }
        if (endChanged) {
            oldChanged.put("endAt", promo.getEndAt().toInstant().toString());
            newChanged.put("endAt", request.endAt().toInstant().toString());
        }
        diff(oldChanged, newChanged, "usageLimit", promo.getUsageLimit(), request.usageLimit());
        if (newChanged.containsKey("value")) {
            // Kèm loại giảm để màn nhật ký biết value là tiền hay phần trăm (BR-F17-03, BR-F17-10).
            oldChanged.put("type", promo.getType().name());
            newChanged.put("type", request.type().name());
        }

        promo.update(request.type(), request.value(), request.maxDiscount(), request.minAmount(),
            request.startAt(), request.endAt(), request.usageLimit());
        Promotion saved = saveCheckingOptimisticLock(promo);

        if (!oldChanged.isEmpty()) {
            auditLogs.record(AuditLogService.UPDATE, "promotions", saved.getId(), saved.getBranchId(),
                oldChanged, newChanged);
        }
        return PromotionDto.of(saved, branchName(saved.getBranchId()), now);
    }

    /** Ngừng mã khuyến mãi ({@code ACTIVE -> INACTIVE}) và ghi nhật ký {@code DEACTIVATE} (UC-F14.2). */
    @Transactional
    public PromotionDto deactivate(CurrentUser me, Long id) {
        Promotion promo = loadOrNotFound(id);
        scope.requireEditable(me, promo);
        if (promo.getStatus() == PromotionStatus.INACTIVE) {
            throw new BusinessRuleException(ALREADY_IN_STATUS);
        }
        promo.deactivate();
        Promotion saved = saveCheckingOptimisticLock(promo);
        auditLogs.record("DEACTIVATE", "promotions", saved.getId(), saved.getBranchId(),
            Map.of("status", PromotionStatus.ACTIVE.name()), Map.of("status", PromotionStatus.INACTIVE.name()));
        return PromotionDto.of(saved, branchName(saved.getBranchId()), vnTime.now());
    }

    /** Mở lại mã khuyến mãi ({@code INACTIVE -> ACTIVE}) và ghi nhật ký {@code ACTIVATE} (UC-F14.2). */
    @Transactional
    public PromotionDto activate(CurrentUser me, Long id) {
        Promotion promo = loadOrNotFound(id);
        scope.requireEditable(me, promo);
        if (promo.getStatus() == PromotionStatus.ACTIVE) {
            throw new BusinessRuleException(ALREADY_IN_STATUS);
        }
        promo.activate();
        Promotion saved = saveCheckingOptimisticLock(promo);
        auditLogs.record("ACTIVATE", "promotions", saved.getId(), saved.getBranchId(),
            Map.of("status", PromotionStatus.INACTIVE.name()), Map.of("status", PromotionStatus.ACTIVE.name()));
        return PromotionDto.of(saved, branchName(saved.getBranchId()), vnTime.now());
    }

    /** Danh sách mã phân trang theo phạm vi chi nhánh, tình trạng hiển thị và một phần mã (UC-F14.3). */
    public PageResponse<PromotionDto> list(CurrentUser me, PromotionDisplayStatus status, String keyword,
            Long requestedBranchId, int page, int size) {
        Long filterBranchId;
        boolean includeChainWide;
        if (me.isOwner()) {
            filterBranchId = requestedBranchId;
            includeChainWide = false;
        } else {
            filterBranchId = scope.managerBranchId(me);
            includeChainWide = true;
        }
        OffsetDateTime now = vnTime.now();
        String statusStr = status == null ? null : status.name();
        String pattern = toLikePattern(keyword);
        Page<Promotion> result = promotions.search(filterBranchId, includeChainWide, statusStr, pattern, now,
            PageRequest.of(page, size));
        Map<Long, String> branchNames = branchNameMap();
        return PageResponse.of(result, p -> PromotionDto.of(p, branchNames.get(p.getBranchId()), now));
    }

    /** Chi tiết một mã khuyến mãi trong phạm vi đọc của người gọi (UC-F14.2, UC-F14.3). */
    public PromotionDto detail(CurrentUser me, Long id) {
        Promotion promo = loadOrNotFound(id);
        scope.requireReadable(me, promo);
        return PromotionDto.of(promo, branchName(promo.getBranchId()), vnTime.now());
    }

    private Promotion loadOrNotFound(Long id) {
        return promotions.findById(id).orElseThrow(() -> new NotFoundException(PromotionScope.PROMOTION_NOT_FOUND));
    }

    private static void validateBusinessRules(PromotionType type, Integer value, Integer maxDiscount,
            OffsetDateTime startAt, OffsetDateTime endAt, Integer usageLimit,
            boolean checkEndInFuture, OffsetDateTime now) {
        if (type == PromotionType.PERCENT) {
            if (value < 1 || value > 100) {
                throw new BusinessRuleException(INVALID_PERCENT_VALUE);
            }
            if (maxDiscount != null && maxDiscount < 1000) {
                throw new BusinessRuleException(INVALID_MAX_DISCOUNT);
            }
        } else {
            if (value < 1000) {
                throw new BusinessRuleException(INVALID_FIXED_VALUE);
            }
            if (maxDiscount != null) {
                throw new BusinessRuleException(MAX_DISCOUNT_ONLY_FOR_PERCENT);
            }
        }
        if (!endAt.toInstant().isAfter(startAt.toInstant())) {
            throw new BusinessRuleException(END_BEFORE_START);
        }
        if (checkEndInFuture && !endAt.toInstant().isAfter(now.toInstant())) {
            throw new BusinessRuleException(END_NOT_IN_FUTURE);
        }
        if (usageLimit != null && usageLimit < 1) {
            throw new BusinessRuleException(INVALID_USAGE_LIMIT);
        }
    }

    private static boolean isDiscountConfigChanged(Promotion promo, UpdatePromotionRequest request) {
        return promo.getType() != request.type()
            || !Objects.equals(promo.getValue(), request.value())
            || !Objects.equals(promo.getMaxDiscount(), request.maxDiscount())
            || !Objects.equals(promo.getMinAmount(), request.minAmount());
    }

    private Promotion saveCheckingDuplicateCode(Promotion promotion) {
        try {
            return promotions.saveAndFlush(promotion);
        } catch (DataIntegrityViolationException ex) {
            String cause = String.valueOf(ex.getMostSpecificCause().getMessage());
            if (cause.contains("promotions_code") || cause.contains("code")) {
                throw new ConflictException(DUPLICATE_CODE);
            }
            throw ex;
        }
    }

    private Promotion saveCheckingOptimisticLock(Promotion promotion) {
        try {
            return promotions.saveAndFlush(promotion);
        } catch (OptimisticLockingFailureException ex) {
            throw new ConflictException(VERSION_CONFLICT);
        }
    }

    private Map<Long, String> branchNameMap() {
        return branchLookup.listAll().stream()
            .collect(Collectors.toMap(BranchOptionRow::id, BranchOptionRow::name, (a, b) -> a));
    }

    private String branchName(Long branchId) {
        if (branchId == null) {
            return null;
        }
        return branchLookup.listAll().stream()
            .filter(b -> branchId.equals(b.id()))
            .map(BranchOptionRow::name)
            .findFirst()
            .orElse(null);
    }

    private static Map<String, Object> createAuditSnapshot(Promotion p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("code", p.getCode());
        map.put("type", p.getType().name());
        map.put("value", p.getValue());
        map.put("maxDiscount", p.getMaxDiscount());
        map.put("minAmount", p.getMinAmount());
        map.put("startAt", p.getStartAt().toInstant().toString());
        map.put("endAt", p.getEndAt().toInstant().toString());
        map.put("usageLimit", p.getUsageLimit());
        return map;
    }

    private static boolean sameInstant(OffsetDateTime a, OffsetDateTime b) {
        Instant ia = a == null ? null : a.toInstant();
        Instant ib = b == null ? null : b.toInstant();
        return Objects.equals(ia, ib);
    }

    private static void diff(Map<String, Object> oldMap, Map<String, Object> newMap,
            String field, Object oldVal, Object newVal) {
        if (!Objects.equals(oldVal, newVal)) {
            oldMap.put(field, oldVal);
            newMap.put(field, newVal);
        }
    }

    private static String toLikePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped = keyword.trim().toLowerCase(Locale.ROOT)
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
