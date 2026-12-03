package vn.edu.hust.nhom6.gym.feature.auditlog.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditActorDto;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditLogDetailDto;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditLogFilter;
import vn.edu.hust.nhom6.gym.feature.auditlog.dto.AuditLogSummaryDto;
import vn.edu.hust.nhom6.gym.feature.auditlog.repository.AuditLogQueryRepository;
import vn.edu.hust.nhom6.gym.feature.auditlog.repository.AuditLogQueryRepository.AuditLogRow;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/**
 * Nghiệp vụ xem, lọc, lấy danh sách người thao tác và xem chi tiết nhật ký hoạt động (UC-F17.2, UC-F17.3).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryService {

    static final String INVALID_DATE_RANGE = "Khoảng thời gian không hợp lệ.";
    static final String NOT_FOUND = "Nhật ký không tồn tại trên hệ thống.";
    static final int DEFAULT_RANGE_DAYS = 7;
    static final int MAX_RANGE_DAYS = 31;

    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE = new TypeReference<>() { };

    private final AuditLogQueryRepository repository;
    private final StaffService staffService;
    private final VnTime time;
    private final JsonMapper jsonMapper;

    public PageResponse<AuditLogSummaryDto> list(CurrentUser me, AuditLogFilter filter) {
        DateRange range = resolveDateRange(filter.fromDate(), filter.toDate());
        Long effectiveBranchId = resolveEffectiveBranchId(me, filter.branchId());
        String entity = normalizeBlankToNull(filter.entity());
        String action = normalizeBlankToNull(filter.action());

        int page = filter.page();
        int size = filter.size();
        int offset = page * size;

        long total = repository.count(range.from(), range.toExclusive(), filter.userId(),
            effectiveBranchId, entity, action);
        List<AuditLogSummaryDto> content = total == 0
            ? List.of()
            : repository.findPage(range.from(), range.toExclusive(), filter.userId(),
                    effectiveBranchId, entity, action, size, offset)
                .stream()
                .map(this::toSummary)
                .toList();
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
        return new PageResponse<>(content, page, size, total, totalPages);
    }

    public List<AuditActorDto> actors(CurrentUser me, LocalDate fromDate, LocalDate toDate) {
        DateRange range = resolveDateRange(fromDate, toDate);
        Long effectiveBranchId = resolveEffectiveBranchId(me, null);
        return repository.findActors(range.from(), range.toExclusive(), effectiveBranchId);
    }

    public AuditLogDetailDto detail(CurrentUser me, Long id) {
        Long requiredBranchId = resolveEffectiveBranchId(me, null);
        AuditLogRow row = repository.findDetailById(id, requiredBranchId)
            .orElseThrow(() -> new NotFoundException(NOT_FOUND));
        return new AuditLogDetailDto(
            row.id(),
            row.createdAt(),
            row.userId(),
            row.actorName(),
            row.actorRole(),
            row.branchId(),
            row.branchName(),
            row.action(),
            row.entity(),
            row.entityId(),
            parseJsonObject(row.oldValueJson()),
            parseJsonObject(row.newValueJson()),
            row.ip()
        );
    }

    /**
     * Phạm vi chi nhánh (BR-F17-06): chủ chuỗi dùng tham số lọc (có thể rỗng để xem toàn chuỗi); quản lý chi nhánh
     * luôn bị giới hạn trong chi nhánh làm việc của mình, bỏ qua tham số {@code requestedBranchId}.
     */
    private Long resolveEffectiveBranchId(CurrentUser me, Long requestedBranchId) {
        if (me.isOwner()) {
            return requestedBranchId;
        }
        return staffService.requireBranchId(me.userId());
    }

    /**
     * Tính khoảng ngày Việt Nam (BR-F17-07, data-model.md mục 4): mặc định 7 ngày gần nhất tính cả hôm nay;
     * thiếu một đầu thì tự suy ra; khoảng dài hơn 31 ngày hoặc {@code fromDate > toDate} báo 400.
     */
    private DateRange resolveDateRange(LocalDate fromDate, LocalDate toDate) {
        LocalDate resolvedTo;
        LocalDate resolvedFrom;
        if (fromDate == null && toDate == null) {
            resolvedTo = time.today();
            resolvedFrom = resolvedTo.minusDays(DEFAULT_RANGE_DAYS - 1L);
        } else if (fromDate == null) {
            resolvedTo = toDate;
            resolvedFrom = resolvedTo.minusDays(DEFAULT_RANGE_DAYS - 1L);
        } else if (toDate == null) {
            resolvedFrom = fromDate;
            resolvedTo = time.today();
        } else {
            resolvedFrom = fromDate;
            resolvedTo = toDate;
        }

        if (resolvedFrom.isAfter(resolvedTo)) {
            throw new InvalidRequestException(INVALID_DATE_RANGE);
        }
        long inclusiveDays = ChronoUnit.DAYS.between(resolvedFrom, resolvedTo) + 1;
        if (inclusiveDays > MAX_RANGE_DAYS) {
            throw new InvalidRequestException(INVALID_DATE_RANGE);
        }
        return new DateRange(time.dayStart(resolvedFrom), time.dayStart(resolvedTo.plusDays(1)));
    }

    private AuditLogSummaryDto toSummary(AuditLogRow row) {
        Map<String, Object> oldMap = parseJsonObject(row.oldValueJson());
        Map<String, Object> newMap = parseJsonObject(row.newValueJson());
        return new AuditLogSummaryDto(
            row.id(),
            row.createdAt(),
            row.userId(),
            row.actorName(),
            row.actorRole(),
            row.branchId(),
            row.branchName(),
            row.action(),
            row.entity(),
            row.entityId(),
            computeChangedFields(oldMap, newMap)
        );
    }

    private Map<String, Object> parseJsonObject(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return null;
        }
        return jsonMapper.readValue(rawJson, MAP_TYPE);
    }

    private static List<String> computeChangedFields(Map<String, Object> oldMap, Map<String, Object> newMap) {
        if ((oldMap == null || oldMap.isEmpty()) && (newMap == null || newMap.isEmpty())) {
            return List.of();
        }
        Set<String> allKeys = new LinkedHashSet<>();
        if (oldMap != null) {
            allKeys.addAll(oldMap.keySet());
        }
        if (newMap != null) {
            allKeys.addAll(newMap.keySet());
        }
        List<String> changed = new ArrayList<>();
        for (String key : allKeys) {
            Object before = oldMap == null ? null : oldMap.get(key);
            Object after = newMap == null ? null : newMap.get(key);
            if (!Objects.equals(before, after)) {
                changed.add(key);
            }
        }
        return changed;
    }

    private static String normalizeBlankToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record DateRange(OffsetDateTime from, OffsetDateTime toExclusive) {
    }
}
