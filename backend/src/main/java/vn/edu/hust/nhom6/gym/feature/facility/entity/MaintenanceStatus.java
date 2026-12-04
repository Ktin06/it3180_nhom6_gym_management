package vn.edu.hust.nhom6.gym.feature.facility.entity;

/** Trạng thái phiếu báo hỏng / bảo trì (V2_04 {@code ck_maintenance_logs_status}, BR-F11-08). */
public enum MaintenanceStatus {
    REPORTED,
    SCHEDULED,
    IN_PROGRESS,
    DONE;

    public boolean isOpen() {
        return this != DONE;
    }
}
