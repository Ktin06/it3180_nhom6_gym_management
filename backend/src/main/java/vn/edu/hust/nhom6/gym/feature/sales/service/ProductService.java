package vn.edu.hust.nhom6.gym.feature.sales.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.nhom6.gym.common.exception.BusinessRuleException;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;
import vn.edu.hust.nhom6.gym.common.exception.NotFoundException;
import vn.edu.hust.nhom6.gym.feature.auditlog.service.AuditLogService;
import vn.edu.hust.nhom6.gym.feature.sales.dto.CreateProductRequest;
import vn.edu.hust.nhom6.gym.feature.sales.dto.ProductDto;
import vn.edu.hust.nhom6.gym.feature.sales.dto.UpdateProductRequest;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;
import vn.edu.hust.nhom6.gym.feature.sales.entity.ProductStatus;
import vn.edu.hust.nhom6.gym.feature.sales.repository.ProductRepository;

/** Dịch vụ quản lý danh mục sản phẩm dùng chung toàn chuỗi (UC-F12.1). */
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PRICE = 100_000_000;
    private static final String ENTITY_PRODUCTS = "products";

    private final ProductRepository productRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public ProductDto create(CreateProductRequest request) {
        String normalizedSku = ProductSkus.normalize(request.sku());
        validatePrice(request.price());
        if (productRepository.existsBySku(normalizedSku)) {
            throw new ConflictException("Mã hàng đã tồn tại.");
        }
        Product product = new Product(
                normalizedSku,
                request.name().trim(),
                request.price(),
                normalizeUnit(request.unit()));
        try {
            product = productRepository.saveAndFlush(product);
        } catch (DataIntegrityViolationException ex) {
            if (isSkuUniqueViolation(ex)) {
                throw new ConflictException("Mã hàng đã tồn tại.");
            }
            throw ex;
        }
        auditLogService.record(
                AuditLogService.CREATE,
                ENTITY_PRODUCTS,
                product.getId(),
                null,
                null,
                Map.of(
                        "sku", product.getSku(),
                        "name", product.getName(),
                        "price", product.getPrice(),
                        "status", product.getStatus().name()));
        return ProductDto.from(product);
    }

    @Transactional
    public ProductDto update(Long id, UpdateProductRequest request) {
        validatePrice(request.price());
        Product product = findOrThrow(id);

        String newName = request.name().trim();
        String newUnit = normalizeUnit(request.unit());
        Integer newPrice = request.price();

        Map<String, Object> oldValues = new LinkedHashMap<>();
        Map<String, Object> newValues = new LinkedHashMap<>();
        if (!Objects.equals(product.getName(), newName)) {
            oldValues.put("name", product.getName());
            newValues.put("name", newName);
        }
        if (!Objects.equals(product.getUnit(), newUnit)) {
            oldValues.put("unit", product.getUnit());
            newValues.put("unit", newUnit);
        }
        if (!Objects.equals(product.getPrice(), newPrice)) {
            oldValues.put("price", product.getPrice());
            newValues.put("price", newPrice);
        }

        product.setName(newName);
        product.setUnit(newUnit);
        product.setPrice(newPrice);
        product = productRepository.save(product);

        if (!newValues.isEmpty()) {
            auditLogService.record(
                    AuditLogService.UPDATE, ENTITY_PRODUCTS, product.getId(), null, oldValues, newValues);
        }
        return ProductDto.from(product);
    }

    @Transactional
    public ProductDto deactivate(Long id) {
        return changeStatus(id, ProductStatus.INACTIVE, AuditLogService.DEACTIVATE);
    }

    @Transactional
    public ProductDto activate(Long id) {
        return changeStatus(id, ProductStatus.ACTIVE, "ACTIVATE");
    }

    private ProductDto changeStatus(Long id, ProductStatus targetStatus, String action) {
        Product product = findOrThrow(id);
        if (product.getStatus() == targetStatus) {
            throw new BusinessRuleException("Sản phẩm đã ở trạng thái này.");
        }
        ProductStatus oldStatus = product.getStatus();
        product.setStatus(targetStatus);
        product = productRepository.save(product);
        auditLogService.record(
                action,
                ENTITY_PRODUCTS,
                product.getId(),
                null,
                Map.of("status", oldStatus.name()),
                Map.of("status", targetStatus.name()));
        return ProductDto.from(product);
    }

    private Product findOrThrow(Long id) {
        return productRepository
                .findById(id)
                .orElseThrow(() -> new NotFoundException("Sản phẩm không tồn tại trên hệ thống."));
    }

    private static void validatePrice(Integer price) {
        if (price == null || price < 0 || price > MAX_PRICE) {
            throw new BusinessRuleException("Giá bán phải từ 0 đến 100.000.000 đ.");
        }
    }

    private static boolean isSkuUniqueViolation(DataIntegrityViolationException ex) {
        Throwable cur = ex;
        while (cur != null) {
            String msg = cur.getMessage();
            if (msg != null && (msg.contains("products_sku_key") || msg.contains("uq_products_sku"))) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private static String normalizeUnit(String unit) {
        if (unit == null) {
            return null;
        }
        String trimmed = unit.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
