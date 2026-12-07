package vn.edu.hust.nhom6.gym.feature.hr.repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import vn.edu.hust.nhom6.gym.feature.auth.entity.UserRole;

/**
 * Truy vấn SQL native lên bảng {@code staff} (và {@code users}) trong phạm vi gói {@code feature/hr}
 * (F13 T007, research R2). Không thêm hàm vào {@code StaffLookupRepository}.
 */
@Repository
@RequiredArgsConstructor
public class HrStaffRepository {
    private static final String SELECT_STAFF = """
        SELECT s.id,
               s.user_id,
               s.branch_id,
               s.staff_code,
               s.full_name,
               s.phone,
               u.role,
               s.base_salary,
               s.commission_rate,
               s.status
        FROM staff s
        JOIN users u ON u.id = s.user_id""";

    private final EntityManager entities;

    /** Bản ghi nhân viên kèm vai trò và thông tin lương phục vụ xếp ca, hiển thị ca và sửa lương. */
    public record StaffRow(
            Long id,
            Long userId,
            Long branchId,
            String staffCode,
            String fullName,
            String phone,
            UserRole role,
            int baseSalary,
            BigDecimal commissionRate,
            String status) {

        public boolean isActive() {
            return "ACTIVE".equals(status);
        }
    }

    public List<StaffRow> listActiveByBranch(Long branchId) {
        NativeQuery<Object[]> query = selectStaffQuery(SELECT_STAFF + """

            WHERE s.branch_id = :branchId
              AND s.status = 'ACTIVE'
            ORDER BY s.id ASC""");
        query.setParameter("branchId", branchId);
        return query.getResultList().stream().map(HrStaffRepository::toRow).toList();
    }

    public Optional<StaffRow> findById(Long id) {
        NativeQuery<Object[]> query = selectStaffQuery(SELECT_STAFF + """

            WHERE s.id = :id""");
        query.setParameter("id", id);
        List<Object[]> rows = query.getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toRow(rows.getFirst()));
    }

    /** Khóa dòng {@code staff} theo {@code id} ({@code FOR UPDATE OF s}) trước khi kiểm trùng ca hoặc sửa lương (R7). */
    public Optional<StaffRow> lockById(Long id) {
        NativeQuery<Object[]> query = selectStaffQuery(SELECT_STAFF + """

            WHERE s.id = :id
            FOR UPDATE OF s""");
        query.setParameter("id", id);
        List<Object[]> rows = query.getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(toRow(rows.getFirst()));
    }

    public Map<Long, StaffRow> findMapByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        NativeQuery<Object[]> query = selectStaffQuery(SELECT_STAFF + """

            WHERE s.id IN (:ids)""");
        query.setParameterList("ids", ids);
        Map<Long, StaffRow> map = new LinkedHashMap<>();
        for (Object[] r : query.getResultList()) {
            StaffRow row = toRow(r);
            map.put(row.id(), row);
        }
        return map;
    }

    /** Chỉ cập nhật {@code base_salary}, {@code commission_rate} và {@code updated_at} (data-model.md mục 1). */
    public void updateSalary(Long id, int baseSalary, BigDecimal commissionRate, OffsetDateTime updatedAt) {
        entities.createNativeQuery("""
            UPDATE staff
            SET base_salary = :baseSalary,
                commission_rate = :commissionRate,
                updated_at = :updatedAt
            WHERE id = :id""")
            .setParameter("baseSalary", baseSalary)
            .setParameter("commissionRate", commissionRate)
            .setParameter("updatedAt", updatedAt)
            .setParameter("id", id)
            .executeUpdate();
    }

    @SuppressWarnings("unchecked")
    private NativeQuery<Object[]> selectStaffQuery(String sql) {
        return entities.createNativeQuery(sql)
            .unwrap(NativeQuery.class)
            .addScalar("id", StandardBasicTypes.LONG)
            .addScalar("user_id", StandardBasicTypes.LONG)
            .addScalar("branch_id", StandardBasicTypes.LONG)
            .addScalar("staff_code", StandardBasicTypes.STRING)
            .addScalar("full_name", StandardBasicTypes.STRING)
            .addScalar("phone", StandardBasicTypes.STRING)
            .addScalar("role", StandardBasicTypes.STRING)
            .addScalar("base_salary", StandardBasicTypes.INTEGER)
            .addScalar("commission_rate", StandardBasicTypes.BIG_DECIMAL)
            .addScalar("status", StandardBasicTypes.STRING);
    }

    private static StaffRow toRow(Object[] r) {
        return new StaffRow(
            (Long) r[0],
            (Long) r[1],
            (Long) r[2],
            (String) r[3],
            (String) r[4],
            (String) r[5],
            UserRole.valueOf((String) r[6]),
            ((Number) r[7]).intValue(),
            (BigDecimal) r[8],
            (String) r[9]);
    }
}
