package vn.edu.hust.nhom6.gym.feature.gamification.service;

import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeDto;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeRequest;
import vn.edu.hust.nhom6.gym.feature.gamification.dto.BadgeUpdateRequest;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.Badge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeRule;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.BadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.MemberBadgeRepository;
import vn.edu.hust.nhom6.gym.feature.gamification.repository.MemberBadgeRepository.BadgeEarnedCount;

/**
 * Nghiệp vụ quản lý danh mục huy hiệu toàn chuỗi dành cho chủ chuỗi (UC-F19.4, BR-F19-10 đến BR-F19-12).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BadgeCatalogService {
    static final String NOT_FOUND = "Huy hiệu không tồn tại trên hệ thống.";
    static final String DUPLICATE_CODE = "Mã huy hiệu đã tồn tại.";
    static final String THRESHOLD_OUT_OF_RANGE = "Mốc của huy hiệu phải từ 1 đến 365 ngày.";
    static final String DUPLICATE_ACTIVE_RULE = "Đã có huy hiệu đang dùng với cùng điều kiện.";
    static final String RULE_LOCKED_WHEN_EARNED =
        "Huy hiệu đã có hội viên đạt, không thể đổi điều kiện. Hãy ngừng dùng và tạo huy hiệu mới.";

    private static final int MIN_THRESHOLD = 1;
    private static final int MAX_THRESHOLD = 365;

    private final BadgeRepository badges;
    private final MemberBadgeRepository memberBadges;

    /** Xem danh sách huy hiệu kèm số lượng hội viên đã đạt (contracts §3). */
    public List<BadgeDto> list(BadgeStatus status) {
        List<Badge> items = status == null
            ? badges.findAllByOrderByIdAsc()
            : badges.findByStatusOrderByIdAsc(status);

        Map<Long, Long> counts = new HashMap<>();
        for (BadgeEarnedCount row : memberBadges.countGroupedByBadgeId()) {
            counts.put(row.getBadgeId(), row.getEarnedCount());
        }

        return items.stream()
            .map(badge -> toDto(badge, counts.getOrDefault(badge.getId(), 0L)))
            .toList();
    }

    /** Thêm mới một huy hiệu đang dùng (contracts §4, BR-F19-10). */
    @Transactional
    public BadgeDto create(BadgeRequest request) {
        validateThreshold(request.threshold());
        if (badges.existsByCode(request.code())) {
            throw new ConflictException(DUPLICATE_CODE);
        }
        BadgeRule rule = new BadgeRule(request.ruleType(), request.threshold());
        ensureNoDuplicateActiveRule(rule, null);

        Badge entity = Badge.create(
            request.code(),
            request.name().trim(),
            normalizeOptional(request.description()),
            normalizeOptional(request.icon()),
            rule);
        Badge saved = saveAndFlushHandlingConstraints(entity);
        return toDto(saved, 0L);
    }

    /**
     * Sửa huy hiệu (contracts §5). Không sửa được {@code code}; khóa dòng huy hiệu ({@code FOR UPDATE}) trước khi
     * kiểm tra {@code earnedCount} để tránh race condition với luồng cấp huy hiệu (BR-F19-11).
     */
    @Transactional
    public BadgeDto update(Long id, BadgeUpdateRequest request) {
        Badge badge = findOrThrowForUpdate(id);
        validateThreshold(request.threshold());

        BadgeRule currentRule = badge.parsedRule();
        BadgeRule newRule = new BadgeRule(request.ruleType(), request.threshold());
        long earnedCount = memberBadges.countByBadgeId(badge.getId());

        if (!currentRule.equals(newRule) && earnedCount > 0) {
            throw new BusinessRuleException(RULE_LOCKED_WHEN_EARNED);
        }
        if (badge.getStatus() == BadgeStatus.ACTIVE) {
            ensureNoDuplicateActiveRule(newRule, badge.getId());
        }

        badge.update(
            request.name().trim(),
            normalizeOptional(request.description()),
            normalizeOptional(request.icon()),
            newRule);
        Badge saved = saveAndFlushHandlingConstraints(badge);
        return toDto(saved, earnedCount);
    }

    /** Ngừng dùng huy hiệu (contracts §6, BR-F19-12). Gọi lặp khi đã {@code INACTIVE} vẫn trả 200. */
    @Transactional
    public BadgeDto deactivate(Long id) {
        Badge badge = findOrThrowForUpdate(id);
        if (badge.getStatus() != BadgeStatus.INACTIVE) {
            badge.deactivate();
            badge = badges.saveAndFlush(badge);
        }
        return toDto(badge, memberBadges.countByBadgeId(badge.getId()));
    }

    /**
     * Dùng lại huy hiệu (contracts §6, BR-F19-10). Chặn 422 nếu đã có huy hiệu {@code ACTIVE} khác trùng điều kiện;
     * gọi lặp khi đã {@code ACTIVE} vẫn trả 200.
     */
    @Transactional
    public BadgeDto activate(Long id) {
        Badge badge = findOrThrowForUpdate(id);
        if (badge.getStatus() != BadgeStatus.ACTIVE) {
            ensureNoDuplicateActiveRule(badge.parsedRule(), badge.getId());
            badge.activate();
            badge = saveAndFlushHandlingConstraints(badge);
        }
        return toDto(badge, memberBadges.countByBadgeId(badge.getId()));
    }

    private Badge findOrThrowForUpdate(Long id) {
        return badges.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private Badge saveAndFlushHandlingConstraints(Badge badge) {
        try {
            return badges.saveAndFlush(badge);
        } catch (DataIntegrityViolationException ex) {
            String message = String.valueOf(ex.getMostSpecificCause().getMessage());
            if (message.contains("uq_badges_active_rule")) {
                throw new BusinessRuleException(DUPLICATE_ACTIVE_RULE);
            }
            if (message.contains("badges_code_key")) {
                throw new ConflictException(DUPLICATE_CODE);
            }
            throw ex;
        }
    }

    private static void validateThreshold(int threshold) {
        if (threshold < MIN_THRESHOLD || threshold > MAX_THRESHOLD) {
            throw new BusinessRuleException(THRESHOLD_OUT_OF_RANGE);
        }
    }

    private void ensureNoDuplicateActiveRule(BadgeRule candidate, Long excludeId) {
        boolean duplicated = badges.findByStatusOrderByIdAsc(BadgeStatus.ACTIVE).stream()
            .filter(other -> excludeId == null || !other.getId().equals(excludeId))
            .anyMatch(other -> other.parsedRule().equals(candidate));
        if (duplicated) {
            throw new BusinessRuleException(DUPLICATE_ACTIVE_RULE);
        }
    }

    private static String normalizeOptional(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static BadgeDto toDto(Badge badge, long earnedCount) {
        BadgeRule rule = badge.parsedRule();
        return new BadgeDto(
            badge.getId(),
            badge.getCode(),
            badge.getName(),
            badge.getDescription(),
            badge.getIconUrl(),
            rule.type(),
            rule.threshold(),
            badge.getStatus(),
            earnedCount,
            badge.getCreatedAt() == null ? null : badge.getCreatedAt().withOffsetSameInstant(ZoneOffset.UTC),
            badge.getUpdatedAt() == null ? null : badge.getUpdatedAt().withOffsetSameInstant(ZoneOffset.UTC));
    }
}
