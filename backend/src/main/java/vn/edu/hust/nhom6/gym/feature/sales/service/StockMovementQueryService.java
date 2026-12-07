package vn.edu.hust.nhom6.gym.feature.sales.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.sales.dto.InventoryRowDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.InventorySummaryDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockMovementDto;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovement;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovementType;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockStatus;
import vn.edu.hust.nhom6.gym.feature.sales.repository.InventoryRepository;
import vn.edu.hust.nhom6.gym.feature.sales.repository.InventoryRepository.InventoryRowProjection;
import vn.edu.hust.nhom6.gym.feature.sales.repository.InventoryRepository.InventorySummaryProjection;
import vn.edu.hust.nhom6.gym.feature.sales.repository.ProductRepository;
import vn.edu.hust.nhom6.gym.feature.sales.repository.StockMovementRepository;

/** Dịch vụ truy vấn bảng tồn kho, tóm tắt cần nhập và lịch sử kho (UC-F12.4). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockMovementQueryService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final List<String> SENTINEL_STOCK_STATUSES = List.of("__NONE__");

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SalesScope salesScope;
    private final VnTime vnTime;
    private final NamedParameterJdbcTemplate namedJdbc;

    public PageResponse<InventoryRowDto> listInventories(
            CurrentUser me,
            Long branchId,
            String q,
            List<StockStatus> stockStatuses,
            ProductStatus productStatus,
            int page,
            int size) {
        validatePageParams(page, size);
        Long scopedBranchId = salesScope.branchForStock(me, branchId);
        String trimmedQ = escapeLike(trimToNull(q));
        String statusStr = productStatus == null ? null : productStatus.name();
        boolean filterStockStatus = stockStatuses != null && !stockStatuses.isEmpty();
        Collection<String> statusNames = filterStockStatus
                ? stockStatuses.stream().map(Enum::name).toList()
                : SENTINEL_STOCK_STATUSES;

        Page<InventoryRowProjection> rows = inventoryRepository.findInventoryRows(
                scopedBranchId,
                trimmedQ,
                statusStr,
                filterStockStatus,
                statusNames,
                PageRequest.of(page, size));

        return PageResponse.of(rows, StockMovementQueryService::toRowDto);
    }

    public InventorySummaryDto summarize(CurrentUser me, Long branchId) {
        Long scopedBranchId = salesScope.branchForStock(me, branchId);
        InventorySummaryProjection summary = inventoryRepository.summarizeActiveProducts(scopedBranchId);
        long low = summary == null ? 0 : summary.getLowCount();
        long out = summary == null ? 0 : summary.getOutCount();
        return new InventorySummaryDto(scopedBranchId, low, out, low + out);
    }

    public PageResponse<StockMovementDto> listMovements(
            CurrentUser me,
            Long branchId,
            Long productId,
            StockMovementType type,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {
        validatePageParams(page, size);
        if (productId == null || productId <= 0) {
            throw new InvalidRequestException("Mã sản phẩm không hợp lệ.");
        }
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new InvalidRequestException("Từ ngày không được sau đến ngày.");
        }

        Long scopedBranchId = salesScope.branchForStock(me, branchId);
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new NotFoundException("Sản phẩm không tồn tại trên hệ thống."));

        OffsetDateTime fromTime = fromDate == null ? null : vnTime.dayStart(fromDate);
        OffsetDateTime toTime = toDate == null ? null : vnTime.dayEnd(toDate);

        Specification<StockMovement> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("branchId"), scopedBranchId));
            predicates.add(cb.equal(root.get("productId"), product.getId()));
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (fromTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromTime));
            }
            if (toTime != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), toTime));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<StockMovement> movements = stockMovementRepository.findAll(
                spec,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))));

        Map<Long, String> actorNames = loadActorNames(movements.getContent());
        Map<Long, String> invoiceCodes = loadInvoiceCodes(movements.getContent());

        return PageResponse.of(movements, m -> StockMovementDto.from(
                m,
                product.getName(),
                m.getInvoiceId() == null ? null : invoiceCodes.get(m.getInvoiceId()),
                actorNames.getOrDefault(m.getCreatedBy(), "Nhân viên #" + m.getCreatedBy()),
                null));
    }

    private Map<Long, String> loadActorNames(List<StockMovement> movements) {
        Set<Long> userIds = movements.stream().map(StockMovement::getCreatedBy).collect(Collectors.toSet());
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new HashMap<>();
        namedJdbc.query(
                "SELECT u.id, COALESCE(s.full_name, CASE WHEN u.role = 'SUPER_ADMIN' THEN 'Chủ chuỗi' ELSE u.email END) AS actor_name "
                        + "FROM users u LEFT JOIN staff s ON s.user_id = u.id WHERE u.id IN (:ids)",
                new MapSqlParameterSource("ids", userIds),
                rs -> {
                    result.put(rs.getLong("id"), rs.getString("actor_name"));
                });
        return result;
    }

    private Map<Long, String> loadInvoiceCodes(List<StockMovement> movements) {
        Set<Long> invoiceIds = movements.stream()
                .map(StockMovement::getInvoiceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (invoiceIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new HashMap<>();
        namedJdbc.query(
                "SELECT id, code FROM invoices WHERE id IN (:ids)",
                new MapSqlParameterSource("ids", invoiceIds),
                rs -> {
                    result.put(rs.getLong("id"), rs.getString("code"));
                });
        return result;
    }

    private static InventoryRowDto toRowDto(InventoryRowProjection row) {
        return new InventoryRowDto(
                row.getProductId(),
                row.getSku(),
                row.getName(),
                row.getUnit(),
                row.getPrice(),
                ProductStatus.valueOf(row.getProductStatus()),
                row.getBranchId(),
                row.getQuantity(),
                row.getMinQuantity(),
                StockStatus.valueOf(row.getStockStatus()));
    }

    private static void validatePageParams(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Số trang phải lớn hơn hoặc bằng 0.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("Kích thước trang phải từ 1 đến 100.");
        }
    }

    private static String escapeLike(String raw) {
        if (raw == null) {
            return null;
        }
        return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
