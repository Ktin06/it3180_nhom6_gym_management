package vn.edu.hust.nhom6.gym.feature.promotion.repository;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import vn.edu.hust.nhom6.gym.feature.promotion.entity.Promotion;

/**
 * Repository quản lý mã khuyến mãi {@code promotions} (F14 T005, research R5, R6).
 */
public interface PromotionRepository extends JpaRepository<Promotion, Long> {

    boolean existsByCode(String code);

    Optional<Promotion> findByCode(String code);

    /** Khóa bi quan dòng mã theo code trước khi kiểm lượt và tăng {@code used_count} (BR-F14-12, research R5). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Promotion p WHERE p.code = :code")
    Optional<Promotion> findByCodeForUpdate(@Param("code") String code);

    /** Khóa bi quan dòng mã theo id trước khi giảm {@code used_count} khi gỡ mã hoặc hủy hóa đơn (research R4, R5). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Promotion p WHERE p.id = :id")
    Optional<Promotion> findByIdForUpdate(@Param("id") Long id);

    /**
     * Danh sách mã phân trang theo phạm vi chi nhánh, tình trạng hiển thị (BR-F14-13) và một phần mã (research R6).
     *
     * <p>{@code includeChainWide = true} dành cho quản lý chi nhánh (xem mã chi nhánh mình và mã toàn chuỗi);
     * {@code includeChainWide = false} dành cho chủ chuỗi (khi {@code branchId == null} xem tất cả, khi có
     * {@code branchId} lọc đúng chi nhánh đó).
     */
    @Query("""
        SELECT p FROM Promotion p
        WHERE (
            :branchId IS NULL
            OR p.branchId = :branchId
            OR (:includeChainWide = true AND p.branchId IS NULL)
        )
        AND (
            :pattern IS NULL
            OR LOWER(p.code) LIKE :pattern ESCAPE '\\'
        )
        AND (
            :displayStatus IS NULL
            OR (
                CASE
                    WHEN p.status = vn.edu.hust.nhom6.gym.feature.promotion.entity.PromotionStatus.INACTIVE THEN 'INACTIVE'
                    WHEN :now < p.startAt THEN 'SCHEDULED'
                    WHEN :now > p.endAt THEN 'EXPIRED'
                    WHEN p.usageLimit IS NOT NULL AND p.usedCount >= p.usageLimit THEN 'USED_UP'
                    ELSE 'RUNNING'
                END
            ) = :displayStatus
        )
        ORDER BY p.createdAt DESC, p.id DESC""")
    Page<Promotion> search(
            @Param("branchId") Long branchId,
            @Param("includeChainWide") boolean includeChainWide,
            @Param("displayStatus") String displayStatus,
            @Param("pattern") String pattern,
            @Param("now") OffsetDateTime now,
            Pageable pageable);
}
