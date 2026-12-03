package vn.edu.hust.nhom6.gym.feature.facility.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import vn.edu.hust.nhom6.gym.feature.facility.entity.Equipment;

/** Repository quản lý thiết bị {@code equipment} (F11 T014, research R2, R5). */
public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    /** Khóa dòng thiết bị trước mọi thao tác ghi (NF6, BR-F11-11, research R2). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Equipment e WHERE e.id = :id")
    Optional<Equipment> findLockedById(@Param("id") Long id);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);
}
