package vn.edu.hust.nhom6.gym.feature.report.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.packagecatalog.entity.PackageType;
import vn.edu.hust.nhom6.gym.feature.report.dto.PackageReportRow;

/**
 * Truy vấn <b>chỉ đọc</b> bằng SQL native có tham số đặt tên cho báo cáo nâng cao F16 (research R2).
 * Không thêm hàm vào repository của chức năng khác.
 */
@Repository
@RequiredArgsConstructor
public class ReportQueryRepository {
    private final EntityManager entities;

    /** Bản ghi thô nhân viên (huấn luyện viên) phục vụ báo cáo theo huấn luyện viên. */
    public record StaffBriefRow(Long staffId, String staffCode, String fullName) { }

    /** Thống kê buổi PT và hoa hồng theo huấn luyện viên (BR-F16-06, BR-F16-07). */
    public record TrainerPtStatsRow(
            Long trainerId,
            long ptDone,
            long ptNoShow,
            long ptUnconfirmed,
            long commission) { }

    /** Thống kê buổi lớp đã diễn ra và lượt đến lớp theo huấn luyện viên (BR-F16-06, R10). */
    public record TrainerClassStatsRow(
            Long trainerId,
            long classSessions,
            long classAttendances) { }

    /** Thống kê thô theo loại lớp (chưa tính tỷ lệ, BR-F16-08). */
    public record ClassStatsRow(
            Long classTypeId,
            String classTypeName,
            long sessions,
            long cancelledSessions,
            long capacity,
            long bookings,
            long attended,
            long noShow) { }

    /** Thống kê thô tỷ lệ gia hạn theo loại gói (BR-F16-09). */
    public record RetentionStatsRow(
            PackageType packageType,
            long expired,
            long renewed) { }

    /**
     * Doanh thu theo từng gói tập từ các hóa đơn {@code PAID} trong khoảng nửa mở {@code [fromInstant, toInstantExclusive)}
     * (BR-F16-03, BR-F16-04). Bắt buộc {@code LEFT JOIN members} để không bỏ sót hóa đơn khách lẻ.
     */
    public List<PackageReportRow> findPackageRevenue(Long branchId, OffsetDateTime fromInstant,
            OffsetDateTime toInstantExclusive) {
        NativeQuery<Object[]> query = native_("""
            SELECT p.id AS package_id,
                   p.code AS package_code,
                   p.name AS package_name,
                   p.type AS package_type,
                   coalesce(sum(ii.quantity), 0) AS quantity,
                   coalesce(sum(ii.amount), 0) AS gross_amount,
                   coalesce(sum(ii.discount_amount), 0) AS discount_amount,
                   coalesce(sum(ii.amount - ii.discount_amount), 0) AS revenue
            FROM invoice_items ii
            JOIN invoices i ON i.id = ii.invoice_id
            LEFT JOIN members m ON m.id = i.member_id
            JOIN packages p ON p.id = ii.package_id
            WHERE (CAST(:branchId AS bigint) IS NULL OR i.branch_id = CAST(:branchId AS bigint))
              AND i.status = 'PAID'
              AND i.paid_at >= :fromInstant
              AND i.paid_at < :toInstantExclusive
              AND ii.item_type = 'PACKAGE'
            GROUP BY p.id, p.code, p.name, p.type
            ORDER BY revenue DESC, p.code ASC""")
            .addScalar("package_id", StandardBasicTypes.LONG)
            .addScalar("package_code", StandardBasicTypes.STRING)
            .addScalar("package_name", StandardBasicTypes.STRING)
            .addScalar("package_type", StandardBasicTypes.STRING)
            .addScalar("quantity", StandardBasicTypes.LONG)
            .addScalar("gross_amount", StandardBasicTypes.LONG)
            .addScalar("discount_amount", StandardBasicTypes.LONG)
            .addScalar("revenue", StandardBasicTypes.LONG);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG)
            .setParameter("fromInstant", fromInstant)
            .setParameter("toInstantExclusive", toInstantExclusive);

        return rows(query).stream()
            .map(r -> new PackageReportRow(
                (Long) r[0],
                (String) r[1],
                (String) r[2],
                PackageType.valueOf((String) r[3]),
                ((Number) r[4]).longValue(),
                ((Number) r[5]).longValue(),
                ((Number) r[6]).longValue(),
                ((Number) r[7]).longValue()))
            .toList();
    }

    /**
     * Tổng doanh thu ({@code amount - discount_amount}) theo từng {@code item_type} ({@code PACKAGE}, {@code PRODUCT},
     * {@code TRANSFER_FEE}) của hóa đơn {@code PAID} trong kỳ (BR-F16-05). Dùng {@code LEFT JOIN members} cho khách lẻ.
     */
    public Map<String, Long> sumRevenueByItemType(Long branchId, OffsetDateTime fromInstant,
            OffsetDateTime toInstantExclusive) {
        NativeQuery<Object[]> query = native_("""
            SELECT ii.item_type AS item_type,
                   coalesce(sum(ii.amount - ii.discount_amount), 0) AS revenue
            FROM invoice_items ii
            JOIN invoices i ON i.id = ii.invoice_id
            LEFT JOIN members m ON m.id = i.member_id
            WHERE (CAST(:branchId AS bigint) IS NULL OR i.branch_id = CAST(:branchId AS bigint))
              AND i.status = 'PAID'
              AND i.paid_at >= :fromInstant
              AND i.paid_at < :toInstantExclusive
            GROUP BY ii.item_type""")
            .addScalar("item_type", StandardBasicTypes.STRING)
            .addScalar("revenue", StandardBasicTypes.LONG);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG)
            .setParameter("fromInstant", fromInstant)
            .setParameter("toInstantExclusive", toInstantExclusive);

        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] r : rows(query)) {
            result.put((String) r[0], ((Number) r[1]).longValue());
        }
        return result;
    }

    /**
     * Thống kê buổi PT theo ngày tập ({@code start_at}, không dùng {@code confirmed_at}) và hoa hồng đã chốt
     * (BR-F16-06, BR-F16-07).
     */
    public Map<Long, TrainerPtStatsRow> findTrainerPtStats(Long branchId, OffsetDateTime fromInstant,
            OffsetDateTime toInstantExclusive, OffsetDateTime now) {
        NativeQuery<Object[]> query = native_("""
            SELECT ps.trainer_id AS trainer_id,
                   count(*) FILTER (WHERE ps.status = 'DONE') AS pt_done,
                   count(*) FILTER (WHERE ps.status = 'NO_SHOW') AS pt_no_show,
                   count(*) FILTER (WHERE ps.status = 'BOOKED' AND ps.end_at < :now) AS pt_unconfirmed,
                   coalesce(sum(ps.commission_amount) FILTER (WHERE ps.status = 'DONE'), 0) AS commission
            FROM pt_sessions ps
            WHERE (CAST(:branchId AS bigint) IS NULL OR ps.branch_id = CAST(:branchId AS bigint))
              AND ps.start_at >= :fromInstant
              AND ps.start_at < :toInstantExclusive
              AND (ps.status IN ('DONE', 'NO_SHOW') OR (ps.status = 'BOOKED' AND ps.end_at < :now))
            GROUP BY ps.trainer_id""")
            .addScalar("trainer_id", StandardBasicTypes.LONG)
            .addScalar("pt_done", StandardBasicTypes.LONG)
            .addScalar("pt_no_show", StandardBasicTypes.LONG)
            .addScalar("pt_unconfirmed", StandardBasicTypes.LONG)
            .addScalar("commission", StandardBasicTypes.LONG);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG)
            .setParameter("fromInstant", fromInstant)
            .setParameter("toInstantExclusive", toInstantExclusive)
            .setParameter("now", now);

        Map<Long, TrainerPtStatsRow> result = new LinkedHashMap<>();
        for (Object[] r : rows(query)) {
            TrainerPtStatsRow stat = new TrainerPtStatsRow(
                (Long) r[0],
                ((Number) r[1]).longValue(),
                ((Number) r[2]).longValue(),
                ((Number) r[3]).longValue(),
                ((Number) r[4]).longValue());
            result.put(stat.trainerId(), stat);
        }
        return result;
    }

    /** Thống kê số buổi lớp đã diễn ra ({@code status <> 'CANCELLED' AND end_at < :now}) và lượt {@code ATTENDED}. */
    public Map<Long, TrainerClassStatsRow> findTrainerClassStats(Long branchId, OffsetDateTime fromInstant,
            OffsetDateTime toInstantExclusive, OffsetDateTime now) {
        NativeQuery<Object[]> query = native_("""
            SELECT cs.trainer_id AS trainer_id,
                   count(DISTINCT cs.id) AS class_sessions,
                   count(cb.id) FILTER (WHERE cb.status = 'ATTENDED') AS class_attendances
            FROM class_sessions cs
            LEFT JOIN class_bookings cb ON cb.class_session_id = cs.id
            WHERE (CAST(:branchId AS bigint) IS NULL OR cs.branch_id = CAST(:branchId AS bigint))
              AND cs.start_at >= :fromInstant
              AND cs.start_at < :toInstantExclusive
              AND cs.status <> 'CANCELLED'
              AND cs.end_at < :now
            GROUP BY cs.trainer_id""")
            .addScalar("trainer_id", StandardBasicTypes.LONG)
            .addScalar("class_sessions", StandardBasicTypes.LONG)
            .addScalar("class_attendances", StandardBasicTypes.LONG);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG)
            .setParameter("fromInstant", fromInstant)
            .setParameter("toInstantExclusive", toInstantExclusive)
            .setParameter("now", now);

        Map<Long, TrainerClassStatsRow> result = new LinkedHashMap<>();
        for (Object[] r : rows(query)) {
            TrainerClassStatsRow stat = new TrainerClassStatsRow(
                (Long) r[0],
                ((Number) r[1]).longValue(),
                ((Number) r[2]).longValue());
            result.put(stat.trainerId(), stat);
        }
        return result;
    }

    /** Danh sách huấn luyện viên đang {@code ACTIVE} thuộc chi nhánh (BR-F16-06). */
    public List<StaffBriefRow> findBranchTrainers(Long branchId) {
        NativeQuery<Object[]> query = native_("""
            SELECT s.id AS staff_id,
                   s.staff_code AS staff_code,
                   s.full_name AS full_name
            FROM staff s
            JOIN users u ON u.id = s.user_id
            WHERE (CAST(:branchId AS bigint) IS NULL OR s.branch_id = CAST(:branchId AS bigint))
              AND s.status = 'ACTIVE'
              AND u.role = 'TRAINER'
            ORDER BY s.full_name ASC, s.id ASC""")
            .addScalar("staff_id", StandardBasicTypes.LONG)
            .addScalar("staff_code", StandardBasicTypes.STRING)
            .addScalar("full_name", StandardBasicTypes.STRING);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG);

        return rows(query).stream()
            .map(r -> new StaffBriefRow((Long) r[0], (String) r[1], (String) r[2]))
            .toList();
    }

    /** Tra cứu thông tin huấn luyện viên bổ sung (đã nghỉ hoặc chi nhánh khác nhưng có buổi dạy trong kỳ). */
    public List<StaffBriefRow> findStaffByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        NativeQuery<Object[]> query = native_("""
            SELECT s.id AS staff_id,
                   s.staff_code AS staff_code,
                   s.full_name AS full_name
            FROM staff s
            WHERE s.id IN (:ids)""")
            .addScalar("staff_id", StandardBasicTypes.LONG)
            .addScalar("staff_code", StandardBasicTypes.STRING)
            .addScalar("full_name", StandardBasicTypes.STRING);
        query.setParameterList("ids", ids);

        return rows(query).stream()
            .map(r -> new StaffBriefRow((Long) r[0], (String) r[1], (String) r[2]))
            .toList();
    }

    /**
     * Thống kê theo loại lớp trong kỳ (BR-F16-08): gom chỗ đặt theo buổi trước trong CTE để không nhân đôi
     * {@code capacity}; buổi chưa kết thúc không tính; buổi {@code CANCELLED} đếm riêng.
     */
    public List<ClassStatsRow> findClassStats(Long branchId, OffsetDateTime fromInstant,
            OffsetDateTime toInstantExclusive, OffsetDateTime now) {
        NativeQuery<Object[]> query = native_("""
            WITH session_bookings AS (
                SELECT cb.class_session_id,
                       count(*) FILTER (WHERE cb.status <> 'CANCELLED') AS bookings,
                       count(*) FILTER (WHERE cb.status = 'ATTENDED') AS attended,
                       count(*) FILTER (WHERE cb.status = 'NO_SHOW') AS no_show
                FROM class_bookings cb
                JOIN class_sessions cs ON cs.id = cb.class_session_id
                WHERE (CAST(:branchId AS bigint) IS NULL OR cs.branch_id = CAST(:branchId AS bigint))
                  AND cs.start_at >= :fromInstant
                  AND cs.start_at < :toInstantExclusive
                  AND cs.status <> 'CANCELLED'
                  AND cs.end_at < :now
                GROUP BY cb.class_session_id
            )
            SELECT ct.id AS class_type_id,
                   ct.name AS class_type_name,
                   count(*) FILTER (WHERE cs.status <> 'CANCELLED' AND cs.end_at < :now) AS sessions,
                   count(*) FILTER (WHERE cs.status = 'CANCELLED') AS cancelled_sessions,
                   coalesce(sum(cs.capacity) FILTER (WHERE cs.status <> 'CANCELLED' AND cs.end_at < :now), 0) AS capacity,
                   coalesce(sum(sb.bookings) FILTER (WHERE cs.status <> 'CANCELLED' AND cs.end_at < :now), 0) AS bookings,
                   coalesce(sum(sb.attended) FILTER (WHERE cs.status <> 'CANCELLED' AND cs.end_at < :now), 0) AS attended,
                   coalesce(sum(sb.no_show) FILTER (WHERE cs.status <> 'CANCELLED' AND cs.end_at < :now), 0) AS no_show
            FROM class_sessions cs
            JOIN class_types ct ON ct.id = cs.class_type_id
            LEFT JOIN session_bookings sb ON sb.class_session_id = cs.id
            WHERE (CAST(:branchId AS bigint) IS NULL OR cs.branch_id = CAST(:branchId AS bigint))
              AND cs.start_at >= :fromInstant
              AND cs.start_at < :toInstantExclusive
              AND (cs.status = 'CANCELLED' OR cs.end_at < :now)
            GROUP BY ct.id, ct.name""")
            .addScalar("class_type_id", StandardBasicTypes.LONG)
            .addScalar("class_type_name", StandardBasicTypes.STRING)
            .addScalar("sessions", StandardBasicTypes.LONG)
            .addScalar("cancelled_sessions", StandardBasicTypes.LONG)
            .addScalar("capacity", StandardBasicTypes.LONG)
            .addScalar("bookings", StandardBasicTypes.LONG)
            .addScalar("attended", StandardBasicTypes.LONG)
            .addScalar("no_show", StandardBasicTypes.LONG);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG)
            .setParameter("fromInstant", fromInstant)
            .setParameter("toInstantExclusive", toInstantExclusive)
            .setParameter("now", now);

        return rows(query).stream()
            .map(r -> new ClassStatsRow(
                (Long) r[0],
                (String) r[1],
                ((Number) r[2]).longValue(),
                ((Number) r[3]).longValue(),
                ((Number) r[4]).longValue(),
                ((Number) r[5]).longValue(),
                ((Number) r[6]).longValue(),
                ((Number) r[7]).longValue()))
            .toList();
    }

    /**
     * Thống kê tỷ lệ gia hạn theo loại gói (BR-F16-09): xét gói bán tại chi nhánh có {@code end_date} trong kỳ và
     * trạng thái {@code ACTIVE/FROZEN/EXPIRED}; coi là đã gia hạn nếu tồn tại gói khác cùng hội viên, cùng loại,
     * mua qua hóa đơn ({@code invoice_item_id IS NOT NULL}), đã thanh toán, bắt đầu sau {@code m.start_date} và không
     * quá {@code m.end_date + renewalDays}.
     */
    public Map<PackageType, RetentionStatsRow> findRetentionStats(Long branchId, LocalDate from, LocalDate to,
            int renewalDays) {
        NativeQuery<Object[]> query = native_("""
            SELECT m.package_type AS package_type,
                   count(*) AS expired,
                   count(*) FILTER (WHERE EXISTS (
                       SELECT 1
                       FROM memberships m2
                       WHERE m2.member_id = m.member_id
                         AND m2.package_type = m.package_type
                         AND m2.id <> m.id
                         AND m2.invoice_item_id IS NOT NULL
                         AND m2.status IN ('UPCOMING', 'ACTIVE', 'FROZEN', 'EXPIRED', 'TRANSFERRED')
                         AND m2.start_date > m.start_date
                         AND m2.start_date <= m.end_date + CAST(:renewalDays AS integer)
                   )) AS renewed
            FROM memberships m
            WHERE (CAST(:branchId AS bigint) IS NULL OR m.sold_branch_id = CAST(:branchId AS bigint))
              AND m.end_date >= CAST(:fromDate AS date)
              AND m.end_date <= CAST(:toDate AS date)
              AND m.status IN ('ACTIVE', 'FROZEN', 'EXPIRED')
            GROUP BY m.package_type""")
            .addScalar("package_type", StandardBasicTypes.STRING)
            .addScalar("expired", StandardBasicTypes.LONG)
            .addScalar("renewed", StandardBasicTypes.LONG);
        query.setParameter("branchId", branchId, StandardBasicTypes.LONG)
            .setParameter("fromDate", from.toString())
            .setParameter("toDate", to.toString())
            .setParameter("renewalDays", renewalDays);

        Map<PackageType, RetentionStatsRow> result = new LinkedHashMap<>();
        for (Object[] r : rows(query)) {
            PackageType type = PackageType.valueOf((String) r[0]);
            result.put(type, new RetentionStatsRow(type, ((Number) r[1]).longValue(), ((Number) r[2]).longValue()));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> native_(String sql) {
        return entities.createNativeQuery(sql).unwrap(NativeQuery.class);
    }

    private static List<Object[]> rows(NativeQuery<Object[]> query) {
        return query.getResultList();
    }
}
