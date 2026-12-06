package vn.edu.hust.nhom6.gym.feature.gamification.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.Badge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;

/**
 * Kho lưu trữ danh mục huy hiệu (bảng {@code badges}, F19).
 */
public interface BadgeRepository extends JpaRepository<Badge, Long> {

    List<Badge> findAllByOrderByIdAsc();

    List<Badge> findByStatusOrderByIdAsc(BadgeStatus status);

    /**
     * Đọc danh sách huy hiệu theo trạng thái với khóa chia sẻ ({@code FOR SHARE}) khi xét cấp huy hiệu,
     * chặn luồng sửa điều kiện ({@code FOR UPDATE}) thay đổi đồng thời giữa lúc đọc điều kiện và ghi
     * {@code member_badges} (BR-F19-11).
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT b FROM Badge b WHERE b.status = :status ORDER BY b.id ASC")
    List<Badge> findByStatusOrderByIdAscForShare(@Param("status") BadgeStatus status);

    /**
     * Khóa ghi ({@code FOR UPDATE}) một dòng huy hiệu khi chủ chuỗi sửa hoặc đổi trạng thái, đảm bảo kiểm tra
     * {@code earnedCount} và cập nhật điều kiện không chạy chồng với luồng cấp huy hiệu (BR-F19-11).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Badge b WHERE b.id = :id")
    Optional<Badge> findByIdForUpdate(@Param("id") Long id);

    Optional<Badge> findByCode(String code);

    boolean existsByCode(String code);
}
