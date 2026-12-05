package vn.edu.hust.nhom6.gym.feature.sales.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.sales.dto.InventoryRowDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.MinQuantityRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockAdjustmentRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockImportRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.StockMovementDto;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Inventory;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovement;
import vn.edu.hust.nhom6.gym.feature.sales.repository.InventoryRepository;
import vn.edu.hust.nhom6.gym.feature.sales.repository.ProductRepository;
import vn.edu.hust.nhom6.gym.feature.sales.repository.StockMovementRepository;
import vn.edu.hust.nhom6.gym.feature.staff.service.StaffService;

/** Dịch vụ quản lý tồn kho chi nhánh (UC-F12.2, UC-F12.3, UC-F12.6). */
@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final int MAX_IMPORT_QUANTITY = 100_000;
    private static final int MAX_ADJUST_ABS = 100_000;
    private static final int MAX_MIN_QUANTITY = 100_000;
    private static final int MAX_UNIT_COST = 100_000_000;
    private static final String ENTITY_INVENTORIES = "inventories";

    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SalesScope salesScope;
    private final StaffService staffService;
    private final AuditLogService auditLogService;

    @Transactional
    public StockMovementDto importStock(CurrentUser me, StockImportRequest request) {
        Long branchId = salesScope.branchForStock(me, request.branchId());
        if (request.quantity() == null || request.quantity() < 1 || request.quantity() > MAX_IMPORT_QUANTITY) {
            throw new BusinessRuleException("Số lượng nhập phải từ 1 đến 100.000.");
        }
        if (request.unitCost() != null && (request.unitCost() < 0 || request.unitCost() > MAX_UNIT_COST)) {
            throw new BusinessRuleException("Giá nhập phải từ 0 đến 100.000.000 đ.");
        }

        Product product = findProductOrThrow(request.productId());
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new BusinessRuleException("Sản phẩm đã ngừng bán, không nhập thêm hàng.");
        }

        Inventory inventory = insertAndLockSingle(branchId, product.getId());
        int newQuantity = inventory.getQuantity() + request.quantity();
        inventory.setQuantity(newQuantity);
        inventoryRepository.save(inventory);

        StockMovement movement = StockMovement.stockIn(
                branchId,
                product.getId(),
                me.userId(),
                request.quantity(),
                request.unitCost(),
                trimToNull(request.note()));
        movement = stockMovementRepository.saveAndFlush(movement);

        return StockMovementDto.from(movement, product.getName(), null, resolveActorName(me), newQuantity);
    }

    @Transactional
    public StockMovementDto adjust(CurrentUser me, StockAdjustmentRequest request) {
        Long branchId = salesScope.branchForStock(me, request.branchId());
        if (request.change() == null || request.change() == 0) {
            throw new BusinessRuleException("Số lượng điều chỉnh phải khác 0.");
        }
        if (request.change() < -MAX_ADJUST_ABS || request.change() > MAX_ADJUST_ABS) {
            throw new BusinessRuleException("Số lượng điều chỉnh vượt giới hạn cho phép.");
        }

        Product product = findProductOrThrow(request.productId());
        Inventory inventory = insertAndLockSingle(branchId, product.getId());
        int oldQuantity = inventory.getQuantity();
        int newQuantity = oldQuantity + request.change();
        if (newQuantity < 0) {
            throw new BusinessRuleException(
                    "Tồn kho sau điều chỉnh không được âm. Tồn hiện tại: " + oldQuantity + ".");
        }

        inventory.setQuantity(newQuantity);
        inventoryRepository.save(inventory);

        String trimmedNote = request.note().trim();
        StockMovement movement = StockMovement.adjust(
                branchId, product.getId(), me.userId(), request.change(), trimmedNote);
        movement = stockMovementRepository.saveAndFlush(movement);

        auditLogService.record(
                "ADJUST_STOCK",
                ENTITY_INVENTORIES,
                inventory.getId(),
                branchId,
                Map.of("quantity", oldQuantity),
                Map.of("quantity", newQuantity, "change", request.change(), "note", trimmedNote));

        return StockMovementDto.from(movement, product.getName(), null, resolveActorName(me), newQuantity);
    }

    @Transactional
    public InventoryRowDto setMinQuantity(CurrentUser me, MinQuantityRequest request) {
        Long branchId = salesScope.branchForStock(me, request.branchId());
        if (request.minQuantity() == null || request.minQuantity() < 0 || request.minQuantity() > MAX_MIN_QUANTITY) {
            throw new BusinessRuleException("Mức cảnh báo phải từ 0 đến 100.000.");
        }

        Product product = findProductOrThrow(request.productId());
        Inventory inventory = insertAndLockSingle(branchId, product.getId());
        inventory.setMinQuantity(request.minQuantity());
        inventory = inventoryRepository.save(inventory);
        return InventoryRowDto.from(product, inventory);
    }

    /**
     * Trừ kho cho hóa đơn đã thanh toán trong cùng giao dịch thu tiền (UC-F12.6, research R4).
     * Khóa dòng tồn theo {@code product_id} tăng dần để tránh deadlock.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void deductForPaidInvoice(Long invoiceId, Long branchId, List<StockLine> lines, Long userId) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Map<Long, Integer> requestedByProduct = new LinkedHashMap<>();
        for (StockLine line : lines) {
            if (line.quantity() <= 0) {
                throw new BusinessRuleException("Số lượng trừ kho phải lớn hơn 0.");
            }
            requestedByProduct.merge(line.productId(), line.quantity(), Integer::sum);
        }

        List<Long> sortedIds = requestedByProduct.keySet().stream().sorted().toList();
        List<Inventory> locked = inventoryRepository.lockAllForUpdate(branchId, sortedIds);
        Map<Long, Inventory> inventoryByProduct = new LinkedHashMap<>();
        for (Inventory inv : locked) {
            inventoryByProduct.put(inv.getProductId(), inv);
        }

        Map<Long, Product> productsById = new LinkedHashMap<>();
        for (Product p : productRepository.findAllById(sortedIds)) {
            productsById.put(p.getId(), p);
        }

        List<StockMovement> movements = new ArrayList<>(sortedIds.size());
        for (Long productId : sortedIds) {
            int required = requestedByProduct.get(productId);
            Inventory inv = inventoryByProduct.get(productId);
            int available = inv == null ? 0 : inv.getQuantity();
            Product product = productsById.get(productId);
            if (product == null) {
                throw new NotFoundException("Không tìm thấy sản phẩm với id: " + productId);
            }
            if (available < required) {
                String unitPart = product.getUnit() == null || product.getUnit().isBlank()
                        ? ""
                        : " " + product.getUnit();
                throw new BusinessRuleException(
                        "Không đủ hàng: " + product.getName() + " chỉ còn " + available + unitPart
                                + ". Hủy hóa đơn này và lập hóa đơn mới.");
            }
            inv.setQuantity(available - required);
            movements.add(StockMovement.stockOut(branchId, productId, invoiceId, userId, required));
        }

        inventoryRepository.saveAll(inventoryByProduct.values());
        stockMovementRepository.saveAll(movements);
    }

    public record StockLine(Long productId, int quantity) {}

    private Inventory insertAndLockSingle(Long branchId, Long productId) {
        inventoryRepository.insertIfMissing(branchId, productId);
        List<Inventory> locked = inventoryRepository.lockAllForUpdate(branchId, List.of(productId));
        if (locked.isEmpty()) {
            throw new IllegalStateException("Không thể khóa dòng tồn kho vừa tạo.");
        }
        return locked.get(0);
    }

    private Product findProductOrThrow(Long productId) {
        return productRepository
                .findById(productId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm với id: " + productId));
    }

    private String resolveActorName(CurrentUser me) {
        return staffService
                .findFullName(me.userId())
                .orElse(me.isOwner() ? "Chủ chuỗi" : "Nhân viên #" + me.userId());
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
