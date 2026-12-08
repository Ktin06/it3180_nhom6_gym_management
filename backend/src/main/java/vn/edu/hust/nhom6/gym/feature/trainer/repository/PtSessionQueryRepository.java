package vn.edu.hust.nhom6.gym.feature.trainer.repository;

import java.time.OffsetDateTime;
import java.util.List;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.PtSessionListItemDto;
import vn.edu.hust.nhom6.gym.feature.trainer.dto.TrainerOptionDto;
import vn.edu.hust.nhom6.gym.feature.trainer.entity.PtSessionStatus;

/**
 * Truy vấn <b>chỉ đọc</b> có tham số cho các API phụ trợ giao diện F9 (S3-44a #347): danh sách huấn luyện viên đang
 * hoạt động, buổi PT của hội viên và buổi PT quá hạn chưa xác nhận của chi nhánh. Đặt riêng trong {@code feature/trainer}
 * để không thêm hàm vào {@code StaffService} hay repository của chức năng khác.
 */
@Repository
@RequiredArgsConstructor
public class PtSessionQueryRepository {
    private static final String PT_SESSION_SELECT = """
        SELECT p.id, p.trainer_id, s.staff_code AS trainer_code, s.full_name AS trainer_name,
               p.member_id, m.member_code, m.full_name AS member_name,
               p.membership_id, p.branch_id, p.start_at, p.end_at,
               p.status, p.confirmed_at, p.cancelled_at, p.note
        FROM pt_sessions p
        JOIN staff s ON s.id = p.trainer_id
        JOIN members m ON m.id = p.member_id
        """;

    private final EntityManager entities;

    /**
     * Huấn luyện viên đang hoạt động (nhân viên {@code ACTIVE}, vai trò {@code TRAINER}, tài khoản chưa {@code DISABLED},
     * chi nhánh {@code ACTIVE}), sắp theo họ tên rồi mã. {@code branchId = null} trả toàn chuỗi.
     */
    public List<TrainerOptionDto> findActiveTrainers(Long branchId) {
        StringBuilder sql = new StringBuilder("""
            SELECT s.id, s.staff_code, s.full_name, s.specialties, s.branch_id
            FROM staff s
            JOIN users u ON u.id = s.user_id
            JOIN branches b ON b.id = s.branch_id
            WHERE s.status = 'ACTIVE'
              AND u.role = 'TRAINER'
              AND u.status <> 'DISABLED'
              AND b.status = 'ACTIVE'
            """);
        if (branchId != null) {
            sql.append(" AND s.branch_id = :branchId");
        }
        sql.append(" ORDER BY s.full_name ASC, s.id ASC");

        NativeQuery<Object[]> query = native_(sql.toString())
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("staff_code", StandardBasicTypes.STRING)
            .addScalar("full_name", StandardBasicTypes.STRING)
            .addScalar("specialties", StandardBasicTypes.STRING)
            .addScalar("branch_id", StandardBasicTypes.LONG);
        if (branchId != null) {
            query.setParameter("branchId", branchId);
        }
        return query.getResultList().stream()
            .map(r -> new TrainerOptionDto((Long) r[0], (String) r[1], (String) r[2], (String) r[3], (Long) r[4]))
            .toList();
    }

    /**
     * Danh sách buổi PT của một hội viên, lọc tùy chọn theo chi nhánh và khoảng nửa mở {@code [fromInclusive, toExclusive)}.
     * Sắp mới nhất trước ({@code start_at DESC, id DESC}).
     */
    public List<PtSessionListItemDto> findMemberPtSessions(Long memberId, Long branchId,
            OffsetDateTime fromInclusive, OffsetDateTime toExclusive) {
        StringBuilder sql = new StringBuilder(PT_SESSION_SELECT)
            .append(" WHERE p.member_id = :memberId");
        if (branchId != null) {
            sql.append(" AND p.branch_id = :branchId");
        }
        if (fromInclusive != null) {
            sql.append(" AND p.start_at >= :from");
        }
        if (toExclusive != null) {
            sql.append(" AND p.start_at < :to");
        }
        sql.append(" ORDER BY p.start_at DESC, p.id DESC");

        NativeQuery<Object[]> query = addPtSessionScalars(native_(sql.toString()))
            .setParameter("memberId", memberId);
        if (branchId != null) {
            query.setParameter("branchId", branchId);
        }
        if (fromInclusive != null) {
            query.setParameter("from", fromInclusive);
        }
        if (toExclusive != null) {
            query.setParameter("to", toExclusive);
        }
        return query.getResultList().stream().map(PtSessionQueryRepository::toPtSessionItem).toList();
    }

    /**
     * Các buổi PT {@code BOOKED} của chi nhánh {@code branchId} có {@code start_at < todayStartUtc} (tức ngày tập theo
     * giờ Việt Nam đã qua 23:59; BR-F9.19), sắp cũ nhất trước để quản lý xử lý theo thứ tự.
     */
    public List<PtSessionListItemDto> findOverdueUnconfirmed(Long branchId, OffsetDateTime todayStartUtc) {
        String sql = PT_SESSION_SELECT + """
             WHERE p.branch_id = :branchId
               AND p.status = 'BOOKED'
               AND p.start_at < :todayStart
            ORDER BY p.start_at ASC, p.id ASC""";

        NativeQuery<Object[]> query = addPtSessionScalars(native_(sql))
            .setParameter("branchId", branchId)
            .setParameter("todayStart", todayStartUtc);
        return query.getResultList().stream().map(PtSessionQueryRepository::toPtSessionItem).toList();
    }

    private static NativeQuery<Object[]> addPtSessionScalars(NativeQuery<Object[]> query) {
        return query
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("trainer_id", StandardBasicTypes.LONG)
            .addScalar("trainer_code", StandardBasicTypes.STRING)
            .addScalar("trainer_name", StandardBasicTypes.STRING)
            .addScalar("member_id", StandardBasicTypes.LONG)
            .addScalar("member_code", StandardBasicTypes.STRING)
            .addScalar("member_name", StandardBasicTypes.STRING)
            .addScalar("membership_id", StandardBasicTypes.LONG)
            .addScalar("branch_id", StandardBasicTypes.LONG)
            .addScalar("start_at", StandardBasicTypes.OFFSET_DATE_TIME)
            .addScalar("end_at", StandardBasicTypes.OFFSET_DATE_TIME)
            .addScalar("status", StandardBasicTypes.STRING)
            .addScalar("confirmed_at", StandardBasicTypes.OFFSET_DATE_TIME)
            .addScalar("cancelled_at", StandardBasicTypes.OFFSET_DATE_TIME)
            .addScalar("note", StandardBasicTypes.STRING);
    }

    private static PtSessionListItemDto toPtSessionItem(Object[] r) {
        return new PtSessionListItemDto(
            (Long) r[0],
            (Long) r[1],
            (String) r[2],
            (String) r[3],
            (Long) r[4],
            (String) r[5],
            (String) r[6],
            (Long) r[7],
            (Long) r[8],
            (OffsetDateTime) r[9],
            (OffsetDateTime) r[10],
            PtSessionStatus.valueOf((String) r[11]),
            (OffsetDateTime) r[12],
            (OffsetDateTime) r[13],
            (String) r[14]);
    }

    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> native_(String sql) {
        return entities.createNativeQuery(sql).unwrap(NativeQuery.class);
    }
}
