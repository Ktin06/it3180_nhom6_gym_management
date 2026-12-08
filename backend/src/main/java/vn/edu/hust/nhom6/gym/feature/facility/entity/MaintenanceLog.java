package vn.edu.hust.nhom6.gym.feature.facility.entity;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hust.nhom6.gym.common.entity.BaseEntity;
import vn.edu.hust.nhom6.gym.common.exception.ConflictException;

/**
 * Phiếu báo hỏng và bảo trì thiết bị (bảng {@code maintenance_logs}, V2_04, F11 T012).
 *
 * <p>Kiểm soát chặt các bước chuyển trạng thái hợp lệ theo BR-F11-08 và gộp báo hỏng vào phiếu {@code SCHEDULED}
 * hẹn trước theo UC-F11.3 A1.
 */
@Entity
@Table(name = "maintenance_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MaintenanceLog extends BaseEntity {
    public static final String INVALID_TRANSITION_MESSAGE = "Phiếu bảo trì đã được cập nhật, vui lòng tải lại.";
    private static final String FALSE_ALARM_PREFIX = "Báo nhầm: ";
    private static final String FALSE_ALARM_MARKER = "báo nhầm";
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Column(name = "equipment_id", nullable = false, updatable = false)
    private Long equipmentId;

    @Column(name = "reported_by", nullable = false, updatable = false)
    private Long reportedBy;

    @Column(name = "issue", nullable = false, columnDefinition = "text")
    private String issue;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MaintenanceStatus status;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "completed_date")
    private LocalDate completedDate;

    @Column(name = "cost")
    private Integer cost;

    public static MaintenanceLog report(Long equipmentId, Long reportedBy, String issue) {
        MaintenanceLog log = new MaintenanceLog();
        log.equipmentId = equipmentId;
        log.reportedBy = reportedBy;
        log.issue = issue;
        log.status = MaintenanceStatus.REPORTED;
        return log;
    }

    public static MaintenanceLog plan(Long equipmentId, Long reportedBy, String issue, LocalDate scheduledDate) {
        MaintenanceLog log = new MaintenanceLog();
        log.equipmentId = equipmentId;
        log.reportedBy = reportedBy;
        log.issue = issue;
        log.status = MaintenanceStatus.SCHEDULED;
        log.scheduledDate = scheduledDate;
        return log;
    }

    /** Hẹn ngày hoặc dời ngày hẹn (BR-F11-08): chỉ hợp lệ từ {@code REPORTED} hoặc {@code SCHEDULED}. */
    public void schedule(LocalDate date) {
        if (status != MaintenanceStatus.REPORTED && status != MaintenanceStatus.SCHEDULED) {
            throw new ConflictException(INVALID_TRANSITION_MESSAGE);
        }
        this.status = MaintenanceStatus.SCHEDULED;
        this.scheduledDate = date;
    }

    /** Bắt đầu sửa (BR-F11-08): chỉ hợp lệ từ {@code REPORTED} hoặc {@code SCHEDULED}. */
    public void start() {
        if (status != MaintenanceStatus.REPORTED && status != MaintenanceStatus.SCHEDULED) {
            throw new ConflictException(INVALID_TRANSITION_MESSAGE);
        }
        this.status = MaintenanceStatus.IN_PROGRESS;
    }

    /** Hoàn tất phiếu (BR-F11-08): hợp lệ từ {@code REPORTED}, {@code SCHEDULED}, {@code IN_PROGRESS}. */
    public void complete(LocalDate date, Integer cost) {
        complete(date, cost, false);
    }

    /**
     * Hoàn tất phiếu, kèm tùy chọn ghi dấu báo nhầm (BR-F11-08, spec mục 6 giả định 5, S3-58).
     * Khi {@code falseAlarm = true}, thêm tiền tố {@code "Báo nhầm: "} vào đầu {@code issue} nếu chưa bắt đầu bằng
     * {@code "Báo nhầm"} (không phân biệt hoa thường).
     */
    public void complete(LocalDate date, Integer cost, boolean falseAlarm) {
        if (status == MaintenanceStatus.DONE) {
            throw new ConflictException(INVALID_TRANSITION_MESSAGE);
        }
        if (falseAlarm) {
            String current = this.issue == null ? "" : this.issue;
            if (!current.stripLeading().toLowerCase(Locale.ROOT).startsWith(FALSE_ALARM_MARKER)) {
                this.issue = FALSE_ALARM_PREFIX + current;
            }
        }
        this.status = MaintenanceStatus.DONE;
        this.completedDate = date;
        this.cost = cost;
    }

    /**
     * Gộp báo hỏng vào phiếu {@code SCHEDULED} đã hẹn trước cho máy đang tốt (UC-F11.3 A1, BR-F11-07).
     * Giữ nguyên {@code status}, {@code scheduledDate}, {@code reportedBy}.
     */
    public void appendBreakdown(LocalDate vnToday, String reporterName, String description) {
        if (status != MaintenanceStatus.SCHEDULED) {
            throw new ConflictException(INVALID_TRANSITION_MESSAGE);
        }
        String line = "[Báo hỏng " + vnToday.format(VN_DATE) + " – " + reporterName + "] " + description;
        this.issue = this.issue + "\n" + line;
    }
}
