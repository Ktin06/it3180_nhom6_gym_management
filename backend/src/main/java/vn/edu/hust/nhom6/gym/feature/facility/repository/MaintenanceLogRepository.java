package vn.edu.hust.nhom6.gym.feature.facility.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceLog;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;

/** Repository quản lý phiếu bảo trì {@code maintenance_logs} (F11 T014). */
public interface MaintenanceLogRepository extends JpaRepository<MaintenanceLog, Long> {

    @Query("""
        SELECT m FROM MaintenanceLog m
        WHERE m.equipmentId = :equipmentId
          AND m.status IN :openStatuses
        ORDER BY m.createdAt DESC, m.id DESC""")
    Optional<MaintenanceLog> findOpenByEquipmentId(@Param("equipmentId") Long equipmentId,
            @Param("openStatuses") Collection<MaintenanceStatus> openStatuses);

    default Optional<MaintenanceLog> findOpenByEquipmentId(Long equipmentId) {
        return findOpenByEquipmentId(equipmentId,
            java.util.List.of(MaintenanceStatus.REPORTED, MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS));
    }
}
