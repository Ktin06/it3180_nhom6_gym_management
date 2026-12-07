package vn.edu.hust.nhom6.gym.feature.sales.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hust.nhom6.gym.feature.sales.entity.Product;

/** Kho lưu trữ danh mục sản phẩm ({@code products}). */
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    Optional<Product> findBySku(String sku);
}
