package vn.edu.hust.nhom6.gym.feature.branch.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import vn.edu.hust.nhom6.gym.feature.branch.entity.Branch;
import vn.edu.hust.nhom6.gym.feature.branch.entity.BranchStatus;

/** Repository quản lý bảng {@code branches} (F18 T008, research R2, R3). */
public interface BranchRepository extends JpaRepository<Branch, Long> {

    List<Branch> findAllByOrderByCodeAsc();

    List<Branch> findByStatusOrderByCodeAsc(BranchStatus status);

    boolean existsByCode(String code);

    /** Khóa dòng chi nhánh ({@code SELECT ... FOR UPDATE}) trước khi sửa, ngừng hoặc mở lại (NF6, research R3). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Branch b WHERE b.id = :id")
    Optional<Branch> findForUpdate(Long id);

    /** Khóa chia sẻ dòng chi nhánh ({@code SELECT ... FOR SHARE}) khi tạo gói để chặn ngừng chi nhánh đồng thời. */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT b FROM Branch b WHERE b.id = :id")
    Optional<Branch> findForShare(Long id);
}
