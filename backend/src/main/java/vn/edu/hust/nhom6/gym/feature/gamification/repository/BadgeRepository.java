package vn.edu.hust.nhom6.gym.feature.gamification.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import vn.edu.hust.nhom6.gym.feature.gamification.entity.Badge;
import vn.edu.hust.nhom6.gym.feature.gamification.entity.BadgeStatus;

/**
 * Kho lưu trữ danh mục huy hiệu (bảng {@code badges}, F19).
 */
public interface BadgeRepository extends JpaRepository<Badge, Long> {

    List<Badge> findAllByOrderByIdAsc();

    List<Badge> findByStatusOrderByIdAsc(BadgeStatus status);

    Optional<Badge> findByCode(String code);

    boolean existsByCode(String code);
}
