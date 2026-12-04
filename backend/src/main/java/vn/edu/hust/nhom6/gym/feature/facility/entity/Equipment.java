package vn.edu.hust.nhom6.gym.feature.facility.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;

/**
 * Thiết bị, máy tập trong chi nhánh (bảng {@code equipment}, V2_03, F11 T011).
 *
 * <p>Không xóa cứng: thanh lý chuyển {@code status = RETIRED} (BR-F11-06). Trạng thái chỉ đổi theo phiếu bảo trì
 * hoặc thanh lý, không cho sửa trực tiếp (BR-F11-05).
 */
@Entity
@Table(name = "equipment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Equipment extends BaseEntity {

    @Column(name = "branch_id", nullable = false, updatable = false)
    private Long branchId;

    @Column(name = "room_id")
    private Long roomId;

    @Column(name = "code", length = 50, unique = true)
    private String code;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "type", length = 50)
    private String type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EquipmentStatus status;

    @Column(name = "purchased_at")
    private LocalDate purchasedAt;

    public static Equipment create(Long branchId, Long roomId, String code, String name, String type,
            LocalDate purchasedAt) {
        Equipment equipment = new Equipment();
        equipment.branchId = branchId;
        equipment.roomId = roomId;
        equipment.code = code;
        equipment.name = name;
        equipment.type = type;
        equipment.status = EquipmentStatus.GOOD;
        equipment.purchasedAt = purchasedAt;
        return equipment;
    }

    public void updateInfo(String name, String code, String type, Long roomId, LocalDate purchasedAt) {
        this.name = name;
        this.code = code;
        this.type = type;
        this.roomId = roomId;
        this.purchasedAt = purchasedAt;
    }

    public void markBroken() {
        this.status = EquipmentStatus.BROKEN;
    }

    public void markMaintenance() {
        this.status = EquipmentStatus.MAINTENANCE;
    }

    public void markGood() {
        this.status = EquipmentStatus.GOOD;
    }

    public void retire() {
        this.status = EquipmentStatus.RETIRED;
    }

    public boolean isRetired() {
        return status == EquipmentStatus.RETIRED;
    }
}
