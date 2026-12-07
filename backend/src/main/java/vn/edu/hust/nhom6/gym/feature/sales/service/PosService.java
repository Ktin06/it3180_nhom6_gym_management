package vn.edu.hust.nhom6.gym.feature.sales.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.InvalidRequestException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.common.security.CurrentUser;
import vn.edu.hust.nhom6.gym.feature.invoice.entity.Invoice;
import vn.edu.hust.nhom6.gym.feature.invoice.dto.InvoiceLineDraft;
import vn.edu.hust.nhom6.gym.feature.invoice.service.InvoiceService;
import vn.edu.hust.nhom6.gym.feature.sales.dto.CreatePosInvoiceRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.PosInvoiceDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.PosInvoiceItemRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.PosProductDto;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Inventory;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;
import vn.edu.hust.nhom6.gym.feature.sales.repository.InventoryRepository;
import vn.edu.hust.nhom6.gym.feature.sales.repository.ProductRepository;

/** Dịch vụ bán hàng tại quầy (POS) (F12, UC-F12.5). */
@Service
@RequiredArgsConstructor
public class PosService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final SalesScope salesScope;
    private final InvoiceService invoiceService;

    /**
     * Danh sách sản phẩm đang bán ({@code ACTIVE}) kèm số tồn tại chi nhánh của người gọi (API 11).
     */
    @Transactional(readOnly = true)
    public List<PosProductDto> sellableProducts(CurrentUser me, String q) {
        Long branchId = salesScope.branchForCounter(me);
        String normalizedQ = escapeLike(trimToNull(q));
        return inventoryRepository.findSellableProducts(branchId, normalizedQ).stream()
                .map(PosProductDto::from)
                .toList();
    }

    /**
     * Lập hóa đơn bán hàng chờ thanh toán cho khách lẻ ({@code member_id = null}, {@code source = COUNTER}).
     * Chỉ kiểm tra còn đủ hàng tại thời điểm lập, không khóa và không trừ kho (BR-F12-09, BR-F12-10).
     */
    @Transactional
    public PosInvoiceDto createInvoice(CurrentUser me, CreatePosInvoiceRequest request) {
        Long branchId = salesScope.branchForCounter(me);

        Set<Long> uniqueProductIds = new HashSet<>();
        for (PosInvoiceItemRequest item : request.items()) {
            if (!uniqueProductIds.add(item.productId())) {
                throw new InvalidRequestException("Mỗi sản phẩm chỉ được xuất hiện một dòng trong hóa đơn.");
            }
        }

        Map<Long, Product> productsById = new HashMap<>();
        for (Product product : productRepository.findAllById(uniqueProductIds)) {
            productsById.put(product.getId(), product);
        }

        for (PosInvoiceItemRequest item : request.items()) {
            if (!productsById.containsKey(item.productId())) {
                throw new NotFoundException("Sản phẩm không tồn tại trên hệ thống.");
            }
        }

        Map<Long, Integer> stockByProductId = new HashMap<>();
        for (Inventory inventory : inventoryRepository.findByBranchIdAndProductIdIn(branchId, uniqueProductIds)) {
            stockByProductId.put(inventory.getProductId(), inventory.getQuantity());
        }

        List<InvoiceLineDraft> lines = new ArrayList<>(request.items().size());
        for (PosInvoiceItemRequest item : request.items()) {
            Product product = productsById.get(item.productId());
            if (product.getStatus() != ProductStatus.ACTIVE) {
                throw new BusinessRuleException("Sản phẩm " + product.getName() + " đã ngừng bán.");
            }
            int available = stockByProductId.getOrDefault(product.getId(), 0);
            if (available < item.quantity()) {
                if (available <= 0) {
                    throw new BusinessRuleException("Sản phẩm " + product.getName() + " đã hết hàng.");
                }
                String unitPart = (product.getUnit() == null || product.getUnit().isBlank())
                        ? ""
                        : " " + product.getUnit();
                throw new BusinessRuleException(
                        "Sản phẩm " + product.getName() + " chỉ còn " + available + unitPart + ".");
            }
            lines.add(InvoiceLineDraft.product(
                    product.getId(), product.getName(), product.getPrice(), item.quantity()));
        }

        Invoice invoice = invoiceService.createCounterInvoice(me.userId(), branchId, null, lines);
        return PosInvoiceDto.from(invoice);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String escapeLike(String value) {
        if (value == null) {
            return null;
        }
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
