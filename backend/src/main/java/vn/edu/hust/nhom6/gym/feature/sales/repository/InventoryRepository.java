package vn.edu.hust.nhom6.gym.feature.sales.repository;

import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Inventory;

/** Kho lưu trữ tồn kho theo chi nhánh ({@code inventories}). */
public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByBranchIdAndProductId(Long branchId, Long productId);

    List<Inventory> findByBranchIdAndProductIdIn(Long branchId, Collection<Long> productIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventory i WHERE i.branchId = :branchId AND i.productId IN :productIds ORDER BY i.productId ASC")
    List<Inventory> lockAllForUpdate(
            @Param("branchId") Long branchId, @Param("productIds") Collection<Long> productIds);

    @Modifying
    @Query(
            value = """
                    INSERT INTO inventories (branch_id, product_id, quantity, min_quantity, version, created_at, updated_at)
                    VALUES (:branchId, :productId, 0, 0, 0, :now, :now)
                    ON CONFLICT (branch_id, product_id) DO NOTHING
                    """,
            nativeQuery = true)
    void insertIfMissing(
            @Param("branchId") Long branchId,
            @Param("productId") Long productId,
            @Param("now") OffsetDateTime now);

    @Query(
            value = """
                    SELECT p.id AS productId,
                           p.sku AS sku,
                           p.name AS name,
                           p.unit AS unit,
                           p.price AS price,
                           p.status AS productStatus,
                           :branchId AS branchId,
                           COALESCE(i.quantity, 0) AS quantity,
                           COALESCE(i.min_quantity, 0) AS minQuantity,
                           CASE
                               WHEN COALESCE(i.quantity, 0) <= 0 THEN 'OUT'
                               WHEN COALESCE(i.quantity, 0) < COALESCE(i.min_quantity, 0) THEN 'LOW'
                               ELSE 'OK'
                           END AS stockStatus
                    FROM products p
                    LEFT JOIN inventories i ON i.product_id = p.id AND i.branch_id = :branchId
                    WHERE (:q IS NULL OR p.sku ILIKE CONCAT('%', :q, '%') ESCAPE '\\' OR p.name ILIKE CONCAT('%', :q, '%') ESCAPE '\\')
                      AND (:productStatus IS NULL OR p.status = :productStatus)
                      AND (:filterStockStatus = FALSE OR (
                          CASE
                              WHEN COALESCE(i.quantity, 0) <= 0 THEN 'OUT'
                              WHEN COALESCE(i.quantity, 0) < COALESCE(i.min_quantity, 0) THEN 'LOW'
                              ELSE 'OK'
                          END
                      ) IN (:stockStatuses))
                    ORDER BY
                        CASE
                            WHEN COALESCE(i.quantity, 0) <= 0 THEN 0
                            WHEN COALESCE(i.quantity, 0) < COALESCE(i.min_quantity, 0) THEN 1
                            ELSE 2
                        END ASC,
                        p.name ASC,
                        p.id ASC
                    """,
            countQuery = """
                    SELECT COUNT(*)
                    FROM products p
                    LEFT JOIN inventories i ON i.product_id = p.id AND i.branch_id = :branchId
                    WHERE (:q IS NULL OR p.sku ILIKE CONCAT('%', :q, '%') ESCAPE '\\' OR p.name ILIKE CONCAT('%', :q, '%') ESCAPE '\\')
                      AND (:productStatus IS NULL OR p.status = :productStatus)
                      AND (:filterStockStatus = FALSE OR (
                          CASE
                              WHEN COALESCE(i.quantity, 0) <= 0 THEN 'OUT'
                              WHEN COALESCE(i.quantity, 0) < COALESCE(i.min_quantity, 0) THEN 'LOW'
                              ELSE 'OK'
                          END
                      ) IN (:stockStatuses))
                    """,
            nativeQuery = true)
    Page<InventoryRowProjection> findInventoryRows(
            @Param("branchId") Long branchId,
            @Param("q") String q,
            @Param("productStatus") String productStatus,
            @Param("filterStockStatus") boolean filterStockStatus,
            @Param("stockStatuses") Collection<String> stockStatuses,
            Pageable pageable);

    @Query(
            value = """
                    SELECT
                        COALESCE(SUM(CASE WHEN COALESCE(i.quantity, 0) > 0 AND COALESCE(i.quantity, 0) < COALESCE(i.min_quantity, 0) THEN 1 ELSE 0 END), 0) AS lowCount,
                        COALESCE(SUM(CASE WHEN COALESCE(i.quantity, 0) <= 0 THEN 1 ELSE 0 END), 0) AS outCount
                    FROM products p
                    LEFT JOIN inventories i ON i.product_id = p.id AND i.branch_id = :branchId
                    WHERE p.status = 'ACTIVE'
                    """,
            nativeQuery = true)
    InventorySummaryProjection summarizeActiveProducts(@Param("branchId") Long branchId);

    @Query(
            value = """
                    SELECT p.id AS productId,
                           p.sku AS sku,
                           p.name AS name,
                           p.unit AS unit,
                           p.price AS price,
                           COALESCE(i.quantity, 0) AS quantity
                    FROM products p
                    LEFT JOIN inventories i ON i.product_id = p.id AND i.branch_id = :branchId
                    WHERE p.status = 'ACTIVE'
                      AND (:q IS NULL OR p.sku ILIKE CONCAT('%', :q, '%') ESCAPE '\\' OR p.name ILIKE CONCAT('%', :q, '%') ESCAPE '\\')
                    ORDER BY p.name ASC, p.id ASC
                    """,
            nativeQuery = true)
    List<PosProductProjection> findSellableProducts(
            @Param("branchId") Long branchId, @Param("q") String q);

    interface PosProductProjection {
        Long getProductId();

        String getSku();

        String getName();

        String getUnit();

        Integer getPrice();

        Integer getQuantity();
    }

    interface InventoryRowProjection {
        Long getProductId();

        String getSku();

        String getName();

        String getUnit();

        Integer getPrice();

        String getProductStatus();

        Long getBranchId();

        Integer getQuantity();

        Integer getMinQuantity();

        String getStockStatus();
    }

    interface InventorySummaryProjection {
        long getLowCount();

        long getOutCount();
    }
}
