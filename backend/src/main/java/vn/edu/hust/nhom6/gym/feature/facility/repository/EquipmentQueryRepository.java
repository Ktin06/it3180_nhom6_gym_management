package vn.edu.hust.nhom6.gym.feature.facility.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.common.dto.PageResponse;
import vn.edu.hust.nhom6.gym.common.time.VnTime;
import vn.edu.hust.nhom6.gym.feature.facility.dto.EquipmentDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.MaintenanceLogDto;
import vn.edu.hust.nhom6.gym.feature.facility.dto.OpenLogDto;
import vn.edu.hust.nhom6.gym.feature.facility.entity.EquipmentStatus;
import vn.edu.hust.nhom6.gym.feature.facility.entity.MaintenanceStatus;

/**
 * Truy vấn chỉ đọc danh sách thiết bị, lịch bảo trì và lịch sử bảo trì (F11 T018, T036, research R6, R7, R8).
 */
@Repository
@RequiredArgsConstructor
public class EquipmentQueryRepository {
    private final EntityManager entities;
    private final VnTime vnTime;

    /**
     * Danh sách thiết bị phân trang kèm phiếu đang mở (BR-F11-06, research R6).
     * Khi {@code status == null}, mặc định ẩn thiết bị {@code RETIRED}.
     */
    public PageResponse<EquipmentDto> search(Long branchId, Long roomId, EquipmentStatus status,
            String keyword, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        if (branchId != null) {
            where.append(" AND e.branch_id = :branchId");
        }
        if (roomId != null) {
            where.append(" AND e.room_id = :roomId");
        }
        if (status != null) {
            where.append(" AND e.status = :status");
        } else {
            where.append(" AND e.status <> 'RETIRED'");
        }
        String pattern = toLikePattern(keyword);
        if (pattern != null) {
            where.append(" AND (LOWER(e.name) LIKE :q ESCAPE '\\' OR LOWER(COALESCE(e.code, '')) LIKE :q ESCAPE '\\')");
        }

        var countQuery = entities.createNativeQuery("SELECT COUNT(*) FROM equipment e" + where);
        bindEquipmentFilters(countQuery, branchId, roomId, status, pattern);
        long total = ((Number) countQuery.getSingleResult()).longValue();
        if (total == 0) {
            return new PageResponse<>(List.of(), page, size, 0, 0);
        }

        String dataSql = equipmentSelectPrefix() + where
            + " ORDER BY r.name ASC NULLS LAST, e.name ASC, e.id ASC LIMIT :limit OFFSET :offset";
        NativeQuery<Object[]> query = buildEquipmentNativeQuery(dataSql);
        bindEquipmentFilters(query, branchId, roomId, status, pattern);
        query.setParameter("limit", size);
        query.setParameter("offset", (long) page * size);

        List<EquipmentDto> content = query.getResultList().stream().map(EquipmentQueryRepository::mapEquipment).toList();
        int totalPages = (int) Math.ceil((double) total / size);
        return new PageResponse<>(content, page, size, total, totalPages);
    }

    public Optional<EquipmentDto> findEquipmentDto(Long equipmentId) {
        String sql = equipmentSelectPrefix() + " WHERE e.id = :id";
        NativeQuery<Object[]> query = buildEquipmentNativeQuery(sql);
        query.setParameter("id", equipmentId);
        return query.getResultList().stream().findFirst().map(EquipmentQueryRepository::mapEquipment);
    }

    /** Kiểm tra phòng thuộc đúng chi nhánh và đang {@code ACTIVE} (BR-F11-04). */
    public boolean isActiveRoomInBranch(Long roomId, Long branchId) {
        Object exists = entities.createNativeQuery("""
            SELECT EXISTS (
                SELECT 1 FROM rooms
                WHERE id = :roomId AND branch_id = :branchId AND status = 'ACTIVE'
            )""")
            .setParameter("roomId", roomId)
            .setParameter("branchId", branchId)
            .getSingleResult();
        return Boolean.TRUE.equals(exists);
    }

    /**
     * Lấy {@code equipment_id} của phiếu bằng truy vấn thuần (không nạp entity {@code MaintenanceLog} vào Hibernate
     * L1 cache trước khi khóa dòng thiết bị, đảm bảo đọc bản mới nhất sau khi chờ khóa NF6).
     */
    public Optional<Long> findEquipmentIdOfLog(Long logId) {
        @SuppressWarnings("unchecked")
        List<Number> rows = entities.createNativeQuery(
                "SELECT equipment_id FROM maintenance_logs WHERE id = :id")
            .setParameter("id", logId)
            .getResultList();
        return rows.stream().findFirst().map(Number::longValue);
    }

    /** Tên hiển thị của người báo: {@code staff.full_name}, chủ chuỗi không có dòng staff lấy {@code users.email} (R7). */
    public String findReporterName(Long userId) {
        @SuppressWarnings("unchecked")
        List<String> rows = entities.createNativeQuery("""
            SELECT COALESCE(s.full_name, u.email)
            FROM users u
            LEFT JOIN staff s ON s.user_id = u.id
            WHERE u.id = :userId""")
            .setParameter("userId", userId)
            .getResultList();
        return rows.stream().findFirst().orElse("");
    }

    public Optional<MaintenanceLogDto> findMaintenanceLogDto(Long logId, boolean canViewCost) {
        String sql = logSelectPrefix() + " WHERE ml.id = :id";
        NativeQuery<Object[]> query = buildLogNativeQuery(sql);
        query.setParameter("id", logId);
        return query.getResultList().stream()
            .findFirst()
            .map(row -> mapLog(row, canViewCost));
    }

    /** Lịch sử bảo trì của một thiết bị, mới nhất trước (BR-F11-10). */
    public PageResponse<MaintenanceLogDto> history(Long equipmentId, int page, int size, boolean canViewCost) {
        long total = ((Number) entities.createNativeQuery(
                "SELECT COUNT(*) FROM maintenance_logs WHERE equipment_id = :equipmentId")
            .setParameter("equipmentId", equipmentId)
            .getSingleResult()).longValue();
        if (total == 0) {
            return new PageResponse<>(List.of(), page, size, 0, 0);
        }
        String sql = logSelectPrefix()
            + " WHERE ml.equipment_id = :equipmentId ORDER BY ml.created_at DESC, ml.id DESC LIMIT :limit OFFSET :offset";
        NativeQuery<Object[]> query = buildLogNativeQuery(sql);
        query.setParameter("equipmentId", equipmentId);
        query.setParameter("limit", size);
        query.setParameter("offset", (long) page * size);
        List<MaintenanceLogDto> content = query.getResultList().stream()
            .map(row -> mapLog(row, canViewCost))
            .toList();
        int totalPages = (int) Math.ceil((double) total / size);
        return new PageResponse<>(content, page, size, total, totalPages);
    }

    /**
     * Lịch bảo trì của chi nhánh (BR-F11-10, contracts/api.md mục 9):
     * mặc định trả các phiếu mở, lọc tùy chọn theo {@code status}, {@code from}, {@code to} trên {@code scheduled_date},
     * sắp theo {@code scheduled_date ASC NULLS LAST, created_at ASC}.
     */
    public PageResponse<MaintenanceLogDto> schedule(Long branchId, MaintenanceStatus status, LocalDate from,
            LocalDate to, int page, int size, boolean canViewCost) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        if (branchId != null) {
            where.append(" AND e.branch_id = :branchId");
        }
        if (status != null) {
            where.append(" AND ml.status = :status");
        } else {
            where.append(" AND ml.status IN ('REPORTED', 'SCHEDULED', 'IN_PROGRESS')");
        }
        if (from != null) {
            where.append(" AND ml.scheduled_date >= :fromDate");
        }
        if (to != null) {
            where.append(" AND ml.scheduled_date <= :toDate");
        }

        var countQuery = entities.createNativeQuery(
            "SELECT COUNT(*) FROM maintenance_logs ml JOIN equipment e ON e.id = ml.equipment_id" + where);
        bindScheduleFilters(countQuery, branchId, status, from, to);
        long total = ((Number) countQuery.getSingleResult()).longValue();
        if (total == 0) {
            return new PageResponse<>(List.of(), page, size, 0, 0);
        }

        String sql = logSelectPrefix() + where
            + " ORDER BY ml.scheduled_date ASC NULLS LAST, ml.created_at ASC, ml.id ASC LIMIT :limit OFFSET :offset";
        NativeQuery<Object[]> query = buildLogNativeQuery(sql);
        bindScheduleFilters(query, branchId, status, from, to);
        query.setParameter("limit", size);
        query.setParameter("offset", (long) page * size);
        List<MaintenanceLogDto> content = query.getResultList().stream()
            .map(row -> mapLog(row, canViewCost))
            .toList();
        int totalPages = (int) Math.ceil((double) total / size);
        return new PageResponse<>(content, page, size, total, totalPages);
    }

    private static String equipmentSelectPrefix() {
        return """
            SELECT e.id, e.branch_id, e.code, e.name, e.type, e.room_id, r.name AS room_name,
                   e.status, e.purchased_at,
                   ol.id AS open_log_id, ol.status AS open_log_status,
                   ol.scheduled_date AS open_log_scheduled_date, ol.issue AS open_log_issue
            FROM equipment e
            LEFT JOIN rooms r ON r.id = e.room_id
            LEFT JOIN LATERAL (
                SELECT ml.id, ml.status, ml.scheduled_date, ml.issue
                FROM maintenance_logs ml
                WHERE ml.equipment_id = e.id
                  AND ml.status IN ('REPORTED', 'SCHEDULED', 'IN_PROGRESS')
                ORDER BY ml.created_at DESC, ml.id DESC
                LIMIT 1
            ) ol ON true""";
    }

    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> buildEquipmentNativeQuery(String sql) {
        return entities.createNativeQuery(sql)
            .unwrap(NativeQuery.class)
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("branch_id", StandardBasicTypes.LONG)
            .addScalar("code", StandardBasicTypes.STRING)
            .addScalar("name", StandardBasicTypes.STRING)
            .addScalar("type", StandardBasicTypes.STRING)
            .addScalar("room_id", StandardBasicTypes.LONG)
            .addScalar("room_name", StandardBasicTypes.STRING)
            .addScalar("status", StandardBasicTypes.STRING)
            .addScalar("purchased_at", StandardBasicTypes.LOCAL_DATE)
            .addScalar("open_log_id", StandardBasicTypes.LONG)
            .addScalar("open_log_status", StandardBasicTypes.STRING)
            .addScalar("open_log_scheduled_date", StandardBasicTypes.LOCAL_DATE)
            .addScalar("open_log_issue", StandardBasicTypes.STRING);
    }

    private static EquipmentDto mapEquipment(Object[] r) {
        Long openLogId = (Long) r[9];
        OpenLogDto openLog = openLogId == null ? null : new OpenLogDto(
            openLogId,
            MaintenanceStatus.valueOf((String) r[10]),
            (LocalDate) r[11],
            (String) r[12]);
        return new EquipmentDto(
            (Long) r[0],
            (Long) r[1],
            (String) r[2],
            (String) r[3],
            (String) r[4],
            (Long) r[5],
            (String) r[6],
            EquipmentStatus.valueOf((String) r[7]),
            (LocalDate) r[8],
            openLog);
    }

    private static String logSelectPrefix() {
        return """
            SELECT ml.id, ml.equipment_id, e.name AS equipment_name, e.code AS equipment_code,
                   r.name AS room_name, e.status AS equipment_status,
                   ml.issue, ml.status, ml.reported_by,
                   COALESCE(s.full_name, u.email) AS reported_by_name,
                   ml.scheduled_date, ml.completed_date, ml.cost, ml.created_at
            FROM maintenance_logs ml
            JOIN equipment e ON e.id = ml.equipment_id
            LEFT JOIN rooms r ON r.id = e.room_id
            JOIN users u ON u.id = ml.reported_by
            LEFT JOIN staff s ON s.user_id = u.id""";
    }

    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> buildLogNativeQuery(String sql) {
        return entities.createNativeQuery(sql)
            .unwrap(NativeQuery.class)
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("equipment_id", StandardBasicTypes.LONG)
            .addScalar("equipment_name", StandardBasicTypes.STRING)
            .addScalar("equipment_code", StandardBasicTypes.STRING)
            .addScalar("room_name", StandardBasicTypes.STRING)
            .addScalar("equipment_status", StandardBasicTypes.STRING)
            .addScalar("issue", StandardBasicTypes.STRING)
            .addScalar("status", StandardBasicTypes.STRING)
            .addScalar("reported_by", StandardBasicTypes.LONG)
            .addScalar("reported_by_name", StandardBasicTypes.STRING)
            .addScalar("scheduled_date", StandardBasicTypes.LOCAL_DATE)
            .addScalar("completed_date", StandardBasicTypes.LOCAL_DATE)
            .addScalar("cost", StandardBasicTypes.INTEGER)
            .addScalar("created_at", StandardBasicTypes.OFFSET_DATE_TIME);
    }

    private MaintenanceLogDto mapLog(Object[] r, boolean canViewCost) {
        OffsetDateTime createdAt = (OffsetDateTime) r[13];
        LocalDate reportedDate = vnTime.toVnDate(createdAt);
        MaintenanceLogDto dto = new MaintenanceLogDto(
            (Long) r[0],
            (Long) r[1],
            (String) r[2],
            (String) r[3],
            (String) r[4],
            EquipmentStatus.valueOf((String) r[5]),
            (String) r[6],
            MaintenanceStatus.valueOf((String) r[7]),
            (Long) r[8],
            (String) r[9],
            reportedDate,
            (LocalDate) r[10],
            (LocalDate) r[11],
            (Integer) r[12],
            createdAt);
        return dto.maskCostIfNeeded(canViewCost);
    }

    private static void bindEquipmentFilters(jakarta.persistence.Query query, Long branchId, Long roomId,
            EquipmentStatus status, String pattern) {
        if (branchId != null) {
            query.setParameter("branchId", branchId);
        }
        if (roomId != null) {
            query.setParameter("roomId", roomId);
        }
        if (status != null) {
            query.setParameter("status", status.name());
        }
        if (pattern != null) {
            query.setParameter("q", pattern);
        }
    }

    private static void bindScheduleFilters(jakarta.persistence.Query query, Long branchId,
            MaintenanceStatus status, LocalDate from, LocalDate to) {
        if (branchId != null) {
            query.setParameter("branchId", branchId);
        }
        if (status != null) {
            query.setParameter("status", status.name());
        }
        if (from != null) {
            query.setParameter("fromDate", from);
        }
        if (to != null) {
            query.setParameter("toDate", to);
        }
    }

    private static String toLikePattern(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped = keyword.trim().toLowerCase(Locale.ROOT)
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
