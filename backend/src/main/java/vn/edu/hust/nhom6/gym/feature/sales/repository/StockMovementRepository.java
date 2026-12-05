package vn.edu.hust.nhom6.gym.feature.sales.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import vn.edu.hust.nhom6.gym.feature.sales.entity.StockMovement;

/** Kho lưu trữ lịch sử biến động kho ({@code stock_movements}). */
public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long>, JpaSpecificationExecutor<StockMovement> {}
